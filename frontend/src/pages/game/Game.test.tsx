import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes, useLocation } from "react-router-dom";
import Game from "./Game";
import type { CardDTO, PlayerTableStateDTO, RoundScoreDTO, TableStateDTO } from "../../services/game";

type GameHook = {
  tableState: TableStateDTO | null;
  loading: boolean;
  uiPhase: string;
  roundScores: RoundScoreDTO[] | null;
  gameFinished: boolean;
  submittingBet: boolean;
  submittingPlayCard: boolean;
};

const m = vi.hoisted(() => ({
  hook: {} as GameHook,
  useGame: vi.fn(),
  makeBetAction: vi.fn(),
  playCardAction: vi.fn(),
  dismissScoreSummary: vi.fn(),
  leaveGame: vi.fn(),
  setTrack: vi.fn(),
  play: vi.fn(),
}));

vi.mock("../../hooks/game/useGame", () => ({ useGame: m.useGame }));
vi.mock("../../hooks/useSoundEffect", () => ({ useSoundEffect: () => ({ play: m.play }) }));
vi.mock("../../hooks/useBackgroundMusic", () => ({
  useBackgroundMusic: () => ({
    setTrack: m.setTrack,
    isMuted: false,
    masterVolume: 1,
    toggleMute: vi.fn(),
    setMasterVolume: vi.fn(),
  }),
}));
vi.mock("../../components/GameChat", () => ({
  default: ({ gameId, alias }: { gameId: number; alias: string }) => (
    <div data-testid="game-chat">{`chat ${gameId} ${alias}`}</div>
  ),
}));

const numberCard: CardDTO = { id: 11, tipoId: "N5", categoria: "NUMERO", palo: "ROJO", numero: 5, descripcion: null };
const gataCard: CardDTO = {
  id: 12,
  tipoId: "GATA",
  categoria: "GATA_LADRONA",
  palo: null,
  numero: null,
  descripcion: "Actúa como Huida o como Ladrón",
};
const policeCard: CardDTO = {
  id: 13,
  tipoId: "POLICIA",
  categoria: "POLICIA",
  palo: null,
  numero: null,
  descripcion: "Nadie gana la baza",
};

function player(overrides: Partial<PlayerTableStateDTO>): PlayerTableStateDTO {
  return {
    jugadorId: 1,
    alias: "ana",
    jugadorIndex: 0,
    cartasRestantes: 3,
    bazasGanadas: 0,
    apuesta: 1,
    esYo: false,
    esTurno: false,
    cartaEnMesa: null,
    ...overrides,
  };
}

function table({
  myTurn = true,
  fase = "JUEGO",
  ...overrides
}: Partial<TableStateDTO> & { myTurn?: boolean; fase?: string } = {}): TableStateDTO {
  return {
    gameId: 7,
    ronda: 3,
    numRondas: 10,
    faseRonda: fase,
    bazaActual: 1,
    turnoJugadorIndex: myTurn ? 0 : 1,
    liderJugadorIndex: 0,
    jugadores: [
      player({ jugadorId: 3, alias: "carl", jugadorIndex: 2 }),
      player({ jugadorId: 1, alias: "ana", jugadorIndex: 0, esYo: true, esTurno: myTurn }),
      player({ jugadorId: 2, alias: "bea", jugadorIndex: 1, esTurno: !myTurn }),
    ],
    miMano: [numberCard, gataCard, policeCard],
    winningCard: null,
    winningPlayerAlias: null,
    winningPlayerIndex: null,
    lastPlayedCard: null,
    lastPlayedPlayerAlias: null,
    lastPlayedPlayerIndex: null,
    ...overrides,
  };
}

function setHook(overrides: Partial<GameHook>) {
  m.hook = { ...m.hook, ...overrides };
}

function Location() {
  return <div data-testid="location">{useLocation().pathname}</div>;
}

const tree = () => (
  <MemoryRouter initialEntries={["/game/7"]}>
    <Routes>
      <Route path="/game/:gameId" element={<><Game /><Location /></>} />
      <Route path="*" element={<Location />} />
    </Routes>
  </MemoryRouter>
);

function renderGame() {
  const utils = render(tree());
  // A fresh element forces React to re-render Game with the updated hook values.
  return { ...utils, update: (o: Partial<GameHook>) => { setHook(o); utils.rerender(tree()); } };
}

const location = () => screen.getByTestId("location").textContent;
const handCard = (tipoId: string) => screen.getByRole("button", { name: `Card ${tipoId}` });

describe("Game", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    m.hook = {
      tableState: table(),
      loading: false,
      uiPhase: "GAMEPLAY",
      roundScores: null,
      gameFinished: false,
      submittingBet: false,
      submittingPlayCard: false,
    };
    m.useGame.mockImplementation(() => ({
      ...m.hook,
      makeBetAction: m.makeBetAction,
      playCardAction: m.playCardAction,
      dismissScoreSummary: m.dismissScoreSummary,
      scoreSummaryDuration: 30000,
      leaveGame: m.leaveGame,
      stompClient: null,
    }));
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("uses the numeric game id and shows a loader until the table arrives", () => {
    setHook({ loading: true, tableState: null });
    renderGame();
    expect(m.useGame).toHaveBeenCalledWith(7);
    expect(screen.getByText("Preparando la mesa de operaciones...")).toBeInTheDocument();
  });

  it("switches to the battle track while mounted and back to the menu track after", () => {
    const { unmount } = renderGame();
    expect(m.setTrack).toHaveBeenCalledWith("battle");
    unmount();
    expect(m.setTrack).toHaveBeenLastCalledWith("menu");
  });

  it("navigates to the ranking when the game finishes", () => {
    setHook({ gameFinished: true });
    renderGame();
    expect(location()).toBe("/game/7/ranking");
  });

  it("shows the round and trick, my seat, rivals in order and the chat", () => {
    renderGame();
    expect(screen.getByText(/Ronda 3\/10/)).toBeInTheDocument();
    expect(screen.getByText("· Baza 1/3")).toBeInTheDocument();
    expect(screen.getByText("A: 1")).toBeInTheDocument();
    expect(screen.getByText("G: 0")).toBeInTheDocument();
    expect(screen.getByText("bea")).toBeInTheDocument();
    expect(screen.getByText("carl")).toBeInTheDocument();
    expect(screen.getByTestId("game-chat")).toHaveTextContent("chat 7 ana");
    expect(screen.getAllByRole("button", { name: /^Card / })).toHaveLength(3);
  });

  it("shows the last played card with 'Tú' when I played it", () => {
    setHook({
      tableState: table({ lastPlayedCard: numberCard, lastPlayedPlayerAlias: "ana", lastPlayedPlayerIndex: 0 }),
    });
    renderGame();
    expect(screen.getByAltText("Carta jugada por ana")).toHaveAttribute("src", "/cards/N5.png");
    expect(screen.getByText("Tú")).toBeInTheDocument();
  });

  it("toggles the winning card drawer", async () => {
    const user = userEvent.setup({ delay: null });
    setHook({ tableState: table({ winningCard: numberCard, winningPlayerAlias: "bea" }) });
    renderGame();

    await user.click(screen.getByRole("button", { name: "Ver carta ganadora" }));
    expect(screen.getByAltText("Carta ganadora")).toHaveAttribute("src", "/cards/N5.png");
    expect(screen.getByRole("heading", { name: "Ganando" })).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Ocultar" }));
    expect(screen.queryByAltText("Carta ganadora")).not.toBeInTheDocument();
  });

  it("opens the hierarchy help during play", async () => {
    const user = userEvent.setup({ delay: null });
    renderGame();
    await user.click(screen.getByRole("button", { name: "Ayuda de jerarquía de cartas" }));
    expect(screen.getByRole("heading", { name: "Jerarquía de Cartas" })).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Cerrar" }));
    expect(screen.queryByRole("heading", { name: "Jerarquía de Cartas" })).not.toBeInTheDocument();
  });

  it("hides the hierarchy help outside betting and play", () => {
    setHook({ tableState: table({ fase: "PUNTUACION" }) });
    renderGame();
    expect(screen.queryByRole("button", { name: "Ayuda de jerarquía de cartas" })).not.toBeInTheDocument();
  });

  describe("turn banner", () => {
    it("announces my turn and plays the notification, then hides after 2s", () => {
      vi.useFakeTimers();
      renderGame();
      expect(screen.getByText("Es tu turno ¡Adelante!")).toBeInTheDocument();
      expect(m.play).toHaveBeenCalled();

      act(() => {
        vi.advanceTimersByTime(2000);
      });
      expect(screen.queryByText("Es tu turno ¡Adelante!")).not.toBeInTheDocument();
    });

    it("announces a rival's turn", () => {
      setHook({ tableState: table({ myTurn: false }) });
      renderGame();
      expect(screen.getByText("Es el turno de bea")).toBeInTheDocument();
    });
  });

  describe("playing a card", () => {
    it("confirms and plays a normal card on my turn", async () => {
      const user = userEvent.setup({ delay: null });
      m.playCardAction.mockResolvedValue(undefined);
      renderGame();

      await user.click(handCard("N5"));
      expect(screen.getByText("¿Jugar esta carta?")).toBeInTheDocument();
      await user.click(screen.getByRole("button", { name: "Jugar carta" }));

      expect(m.playCardAction).toHaveBeenCalledWith(11, undefined);
      await waitFor(() => expect(screen.queryByText("¿Jugar esta carta?")).not.toBeInTheDocument());
    });

    it("cancels the selection", async () => {
      const user = userEvent.setup({ delay: null });
      renderGame();
      await user.click(handCard("N5"));
      await user.click(screen.getByRole("button", { name: "Cancelar" }));
      expect(screen.queryByText("¿Jugar esta carta?")).not.toBeInTheDocument();
      expect(m.playCardAction).not.toHaveBeenCalled();
    });

    it("reveals the card description on demand on my turn", async () => {
      const user = userEvent.setup({ delay: null });
      renderGame();
      await user.click(handCard("POLICIA"));
      expect(screen.queryByText("Nadie gana la baza")).not.toBeInTheDocument();
      await user.click(screen.getByRole("button", { name: "Info ▾" }));
      expect(screen.getByText("Nadie gana la baza")).toBeInTheDocument();
      expect(screen.getByRole("button", { name: "Info ▴" })).toBeInTheDocument();
    });

    it("shows the play error from a rejected play", async () => {
      const user = userEvent.setup({ delay: null });
      m.playCardAction.mockRejectedValue(new Error("Debes seguir el palo"));
      renderGame();

      await user.click(handCard("N5"));
      await user.click(screen.getByRole("button", { name: "Jugar carta" }));

      expect(await screen.findByText("Debes seguir el palo")).toBeInTheDocument();
    });

    it("asks how to play the Gata Ladrona and plays it in the chosen mode", async () => {
      const user = userEvent.setup({ delay: null });
      m.playCardAction.mockResolvedValue(undefined);
      renderGame();

      await user.click(handCard("GATA"));
      expect(screen.getByRole("heading", { name: "Elige cómo jugarla" })).toBeInTheDocument();
      await user.click(screen.getByRole("button", { name: "Ladrón" }));

      expect(screen.getByText("¿Jugar esta carta como Ladrón?")).toBeInTheDocument();
      await user.click(screen.getByRole("button", { name: "Jugar carta" }));
      expect(m.playCardAction).toHaveBeenCalledWith(12, "LADRON");
    });

    it("closes the Gata Ladrona chooser without playing", async () => {
      const user = userEvent.setup({ delay: null });
      renderGame();
      await user.click(handCard("GATA"));
      await user.click(screen.getByRole("button", { name: "Cerrar" }));
      expect(screen.queryByRole("heading", { name: "Elige cómo jugarla" })).not.toBeInTheDocument();
      expect(m.playCardAction).not.toHaveBeenCalled();
    });

    it("shows card info with a close button when it is not my turn", async () => {
      const user = userEvent.setup({ delay: null });
      setHook({ tableState: table({ myTurn: false }) });
      renderGame();

      await user.click(handCard("GATA"));
      expect(screen.queryByRole("heading", { name: "Elige cómo jugarla" })).not.toBeInTheDocument();
      expect(screen.getByText("Información de la carta")).toBeInTheDocument();
      expect(screen.getByText("Actúa como Huida o como Ladrón")).toBeInTheDocument();
      expect(screen.queryByRole("button", { name: "Jugar carta" })).not.toBeInTheDocument();

      await user.click(screen.getByRole("button", { name: "Cerrar" }));
      expect(screen.queryByText("Información de la carta")).not.toBeInTheDocument();
    });

    it("says there is no description for a plain card off-turn", async () => {
      const user = userEvent.setup({ delay: null });
      setHook({ tableState: table({ myTurn: false }) });
      renderGame();
      await user.click(handCard("N5"));
      expect(screen.getByText("Sin descripción disponible")).toBeInTheDocument();
    });

    it("closes the overlay when my turn ends", async () => {
      const user = userEvent.setup({ delay: null });
      const { update } = renderGame();
      await user.click(handCard("N5"));
      expect(screen.getByText("¿Jugar esta carta?")).toBeInTheDocument();

      update({ tableState: table({ myTurn: false }) });
      expect(screen.queryByText("¿Jugar esta carta?")).not.toBeInTheDocument();
      expect(screen.queryByText("Sin descripción disponible")).not.toBeInTheDocument();
    });

    // The overlay must follow isMyPlayTurn, not canPlayCard: while a play is in
    // flight it keeps the confirm dialog (with a pending button) instead of
    // flipping to the read-only "info" view.
    it("keeps the confirm dialog with a pending button while the play is in flight", async () => {
      const user = userEvent.setup({ delay: null });
      const { update } = renderGame();
      await user.click(handCard("N5"));

      update({ submittingPlayCard: true });

      expect(screen.getByText("¿Jugar esta carta?")).toBeInTheDocument();
      expect(screen.getByRole("button", { name: "Jugando..." })).toBeDisabled();
      expect(screen.queryByRole("button", { name: "Cerrar" })).not.toBeInTheDocument();
      expect(screen.queryByText("Sin descripción disponible")).not.toBeInTheDocument();
    });

    it("keeps the Gata Ladrona mode prompt while its play is in flight", async () => {
      const user = userEvent.setup({ delay: null });
      const { update } = renderGame();
      await user.click(handCard("GATA"));
      await user.click(screen.getByRole("button", { name: "Huida" }));

      update({ submittingPlayCard: true });

      expect(screen.getByText("¿Jugar esta carta como Huida?")).toBeInTheDocument();
      expect(screen.getByRole("button", { name: "Jugando..." })).toBeDisabled();
      expect(screen.queryByText("Información de la carta")).not.toBeInTheDocument();
    });

    it("keeps the Gata Ladrona chooser when a play is in flight on my turn", async () => {
      const user = userEvent.setup({ delay: null });
      setHook({ submittingPlayCard: true });
      renderGame();

      await user.click(handCard("GATA"));

      expect(screen.getByRole("heading", { name: "Elige cómo jugarla" })).toBeInTheDocument();
      expect(screen.queryByText("Información de la carta")).not.toBeInTheDocument();
    });

    it("selects a card dropped on the play area on my turn", () => {
      const { container } = renderGame();
      const dataTransfer = { setData: vi.fn(), getData: vi.fn().mockReturnValue("11") };

      fireEvent.dragStart(handCard("N5"), { dataTransfer });
      expect(dataTransfer.setData).toHaveBeenCalledWith("cardId", "11");

      const playArea = container.querySelector(".play-area") as HTMLElement;
      fireEvent.dragOver(playArea, { dataTransfer });
      fireEvent.drop(playArea, { dataTransfer });

      expect(screen.getByText("¿Jugar esta carta?")).toBeInTheDocument();
    });

    it("ignores drags when it is not my turn", () => {
      setHook({ tableState: table({ myTurn: false }) });
      const { container } = renderGame();
      const dataTransfer = { setData: vi.fn(), getData: vi.fn().mockReturnValue("11") };

      expect(handCard("N5")).toHaveAttribute("draggable", "false");
      fireEvent.dragStart(handCard("N5"), { dataTransfer });
      expect(dataTransfer.setData).not.toHaveBeenCalled();

      fireEvent.drop(container.querySelector(".play-area") as HTMLElement, { dataTransfer });
      expect(screen.queryByText("Sin descripción disponible")).not.toBeInTheDocument();
    });
  });

  describe("betting", () => {
    function bettingTable(myTurn = true) {
      return table({
        fase: "APUESTAS",
        ronda: 2,
        jugadores: [
          player({ jugadorId: 1, alias: "ana", jugadorIndex: 0, esYo: true, esTurno: myTurn, apuesta: null }),
          player({ jugadorId: 2, alias: "bea", jugadorIndex: 1, esTurno: !myTurn, apuesta: null }),
          player({ jugadorId: 3, alias: "carl", jugadorIndex: 2, apuesta: null }),
        ],
      });
    }

    it("lets me select and confirm a bet", async () => {
      const user = userEvent.setup({ delay: null });
      m.makeBetAction.mockResolvedValue(undefined);
      setHook({ tableState: bettingTable(), uiPhase: "BETTING" });
      renderGame();

      expect(screen.getByText("Fase de apuestas")).toBeInTheDocument();
      expect(screen.getByRole("button", { name: "Confirmar apuesta" })).toBeDisabled();
      await user.click(screen.getByRole("button", { name: "1" }));
      await user.click(screen.getByRole("button", { name: "Confirmar apuesta" }));
      expect(m.makeBetAction).toHaveBeenCalledWith(1);
    });

    it("shows the bet error", async () => {
      const user = userEvent.setup({ delay: null });
      m.makeBetAction.mockRejectedValue(new Error("Apuesta no válida"));
      setHook({ tableState: bettingTable(), uiPhase: "BETTING" });
      renderGame();

      await user.click(screen.getByRole("button", { name: "2" }));
      await user.click(screen.getByRole("button", { name: "Confirmar apuesta" }));
      expect(await screen.findByText("Apuesta no válida")).toBeInTheDocument();
    });

    it("waits for the active player when it is not my turn", () => {
      setHook({ tableState: bettingTable(false), uiPhase: "BETTING" });
      renderGame();
      expect(screen.getByText(/Esperando que el jugador/)).toHaveTextContent("bea");
      expect(screen.queryByRole("button", { name: "Confirmar apuesta" })).not.toBeInTheDocument();
    });

    it("hides the betting modal and shows the preview overlay during the hand preview", () => {
      setHook({ tableState: bettingTable(), uiPhase: "HAND_PREVIEW" });
      renderGame();
      expect(screen.getByRole("heading", { name: "Prepárate para apostar" })).toBeInTheDocument();
      expect(screen.queryByText("Fase de apuestas")).not.toBeInTheDocument();
    });

    it("hides the betting modal while shuffling", () => {
      setHook({ tableState: bettingTable(), uiPhase: "SHUFFLING" });
      renderGame();
      expect(screen.queryByText("Fase de apuestas")).not.toBeInTheDocument();
      expect(screen.queryByRole("heading", { name: "Prepárate para apostar" })).not.toBeInTheDocument();
    });
  });

  describe("score summary", () => {
    const roundScores: RoundScoreDTO[] = [
      {
        alias: "ana",
        bet: 1,
        wonTricks: 1,
        roundBasePoints: 20,
        trickBonusPoints: 10,
        roundTotalPoints: 30,
        accumulatedScore: 30,
        isWinner: true,
      },
    ];

    it("shows the summary and dismisses it", async () => {
      const user = userEvent.setup({ delay: null });
      setHook({ uiPhase: "SCORE_SUMMARY", roundScores });
      renderGame();

      expect(screen.getByRole("dialog", { name: "Resumen de Puntos" })).toBeInTheDocument();
      await user.click(screen.getByRole("button", { name: "Continuar" }));
      expect(m.dismissScoreSummary).toHaveBeenCalledTimes(1);
    });

    it("does not show an empty summary", () => {
      setHook({ uiPhase: "SCORE_SUMMARY", roundScores: [] });
      renderGame();
      expect(screen.queryByRole("dialog", { name: "Resumen de Puntos" })).not.toBeInTheDocument();
    });
  });

  describe("leaving", () => {
    it("warns that a three-player game will end and leaves to the games list", async () => {
      const user = userEvent.setup({ delay: null });
      m.leaveGame.mockResolvedValue(undefined);
      renderGame();

      await user.click(screen.getByRole("button", { name: "Salir de la partida" }));
      const modal = within(
        screen.getByRole("heading", { name: "¿Abandonar la partida?" }).closest(".modal-content") as HTMLElement,
      );
      expect(modal.getByText("Al abandonar, la partida finalizará automáticamente.")).toBeInTheDocument();
      await user.click(modal.getByRole("button", { name: "Sí, abandonar" }));

      expect(m.leaveGame).toHaveBeenCalledTimes(1);
      await waitFor(() => expect(location()).toBe("/games/public"));
    });

    it("leaves to the games list even if the request fails", async () => {
      const user = userEvent.setup({ delay: null });
      m.leaveGame.mockRejectedValue(new Error("fail"));
      renderGame();

      await user.click(screen.getByRole("button", { name: "Salir de la partida" }));
      await user.click(screen.getByRole("button", { name: "Sí, abandonar" }));

      await waitFor(() => expect(location()).toBe("/games/public"));
    });

    it("does not warn about ending the game with more than three active players", async () => {
      const user = userEvent.setup({ delay: null });
      const base = table();
      setHook({
        tableState: {
          ...base,
          jugadores: [...base.jugadores, player({ jugadorId: 4, alias: "dan", jugadorIndex: 3 })],
        },
      });
      renderGame();

      await user.click(screen.getByRole("button", { name: "Salir de la partida" }));
      expect(screen.queryByText("Al abandonar, la partida finalizará automáticamente.")).not.toBeInTheDocument();
      await user.click(screen.getByRole("button", { name: "Quedarme" }));
      expect(screen.queryByRole("heading", { name: "¿Abandonar la partida?" })).not.toBeInTheDocument();
      expect(m.leaveGame).not.toHaveBeenCalled();
    });
  });
});
