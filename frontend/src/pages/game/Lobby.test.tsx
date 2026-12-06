import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { act, fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes, useLocation } from "react-router-dom";
import Lobby from "./Lobby";
import type { LobbyData } from "../../services/lobby";

type LobbyHook = {
  lobby: LobbyData | null;
  loading: boolean;
  leaving: boolean;
  error: string | null;
  kicked: boolean;
  gameStarted: boolean;
};

const m = vi.hoisted(() => ({
  hook: {} as LobbyHook,
  useLobby: vi.fn(),
  leave: vi.fn(),
  start: vi.fn(),
  user: { alias: "ana" } as { alias: string } | null,
}));

vi.mock("../../hooks/useLobby", () => ({ useLobby: m.useLobby }));
vi.mock("../../auth/useAuth", () => ({ useAuth: () => ({ user: m.user }) }));

function Location() {
  return <div data-testid="location">{useLocation().pathname}</div>;
}

function renderLobby() {
  return render(
    <MemoryRouter initialEntries={["/lobby/5"]}>
      <Routes>
        <Route path="/lobby/:gameId" element={<><Lobby /><Location /></>} />
        <Route path="*" element={<Location />} />
      </Routes>
    </MemoryRouter>,
  );
}

const location = () => screen.getByTestId("location").textContent;

function lobbyData(overrides: Partial<LobbyData> = {}): LobbyData {
  return {
    id: 5,
    maxJugadores: 4,
    numRondas: 6,
    esPrivada: false,
    codigo: null,
    estado: "LOBBY",
    anfitrion: "ana",
    scoringMethod: "CLASSIC",
    jugadores: [
      { alias: "ana", esAnfitrion: true },
      { alias: "bea", esAnfitrion: false },
      { alias: "carl", esAnfitrion: false },
    ],
    ...overrides,
  };
}

function modalByTitle(title: string) {
  return within(screen.getByRole("heading", { name: title }).closest(".modal-content") as HTMLElement);
}

describe("Lobby", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    m.user = { alias: "ana" };
    m.hook = { lobby: lobbyData(), loading: false, leaving: false, error: null, kicked: false, gameStarted: false };
    m.useLobby.mockImplementation(() => ({ ...m.hook, leave: m.leave, start: m.start }));
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("loads the lobby for the numeric game id from the URL", () => {
    renderLobby();
    expect(m.useLobby).toHaveBeenCalledWith(5);
  });

  it("shows a loading state", () => {
    m.hook.loading = true;
    renderLobby();
    expect(screen.getByText("Entrando a la guarida...")).toBeInTheDocument();
  });

  it("shows the hook error and goes back to the games list", async () => {
    const user = userEvent.setup({ delay: null });
    m.hook.error = "No se pudo cargar la sala.";
    renderLobby();
    expect(screen.getByRole("heading", { name: "El golpe ha fallado" })).toBeInTheDocument();
    expect(screen.getByText("No se pudo cargar la sala.")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Volver al Gremio" }));
    expect(location()).toBe("/games/public");
  });

  it("shows a fallback when there is no lobby", () => {
    m.hook.lobby = null;
    renderLobby();
    expect(screen.getByText("No se ha podido encontrar la sala.")).toBeInTheDocument();
  });

  it("shows players, host badge, me, empty seats and the game settings", () => {
    m.hook.lobby = lobbyData({ esPrivada: false, scoringMethod: "THIEF_COUNT" });
    renderLobby();
    expect(screen.getByText(/Misión de\s+ana \(Pública\)/)).toBeInTheDocument();
    expect(screen.getByText("Recuento del ladrón")).toBeInTheDocument();
    expect(screen.getByText("Ladrones: 3 / 4 - Rondas: 6")).toBeInTheDocument();
    expect(screen.getByText("LÍDER")).toBeInTheDocument();
    expect(screen.getByText("ana (Tú)")).toBeInTheDocument();
    expect(screen.getByText("bea")).toBeInTheDocument();
    expect(screen.getAllByText("Esperando...")).toHaveLength(1);
  });

  describe("start", () => {
    it("is hidden for non-host players", () => {
      m.user = { alias: "bea" };
      renderLobby();
      expect(screen.queryByRole("button", { name: "Iniciar Golpe" })).not.toBeInTheDocument();
      expect(screen.getByText("bea (Tú)")).toBeInTheDocument();
    });

    it("is disabled with fewer than 3 players", () => {
      m.hook.lobby = lobbyData({ jugadores: [{ alias: "ana", esAnfitrion: true }, { alias: "bea", esAnfitrion: false }] });
      renderLobby();
      const btn = screen.getByRole("button", { name: "Iniciar Golpe" });
      expect(btn).toBeDisabled();
      expect(btn).toHaveAttribute("title", "Falta equipo para el golpe");
    });

    it("starts directly when the room is full", async () => {
      const user = userEvent.setup({ delay: null });
      m.hook.lobby = lobbyData({ maxJugadores: 3 });
      renderLobby();
      await user.click(screen.getByRole("button", { name: "Iniciar Golpe" }));
      expect(m.start).toHaveBeenCalledTimes(1);
      expect(screen.queryByRole("heading", { name: "¿Iniciar sin sala completa?" })).not.toBeInTheDocument();
    });

    it("asks for confirmation when there are empty seats", async () => {
      const user = userEvent.setup({ delay: null });
      renderLobby();
      await user.click(screen.getByRole("button", { name: "Iniciar Golpe" }));
      expect(m.start).not.toHaveBeenCalled();

      const modal = modalByTitle("¿Iniciar sin sala completa?");
      expect(modal.getByText(/Aún quedan 1 hueco\/s vacío\/s/)).toBeInTheDocument();
      await user.click(modal.getByRole("button", { name: "Iniciar igualmente" }));
      expect(m.start).toHaveBeenCalledTimes(1);
      expect(screen.queryByRole("heading", { name: "¿Iniciar sin sala completa?" })).not.toBeInTheDocument();
    });

    it("does not start when waiting is chosen", async () => {
      const user = userEvent.setup({ delay: null });
      renderLobby();
      await user.click(screen.getByRole("button", { name: "Iniciar Golpe" }));
      await user.click(screen.getByRole("button", { name: "Esperar" }));
      expect(m.start).not.toHaveBeenCalled();
      expect(screen.queryByRole("heading", { name: "¿Iniciar sin sala completa?" })).not.toBeInTheDocument();
    });
  });

  describe("leave", () => {
    it("leaves after confirmation and goes to the games list", async () => {
      const user = userEvent.setup({ delay: null });
      m.leave.mockResolvedValue(true);
      renderLobby();

      await user.click(screen.getByRole("button", { name: "Abandonar Sala" }));
      await user.click(modalByTitle("¿Abandonar el golpe?").getByRole("button", { name: "Huir cobardemente" }));

      expect(m.leave).toHaveBeenCalledTimes(1);
      await waitFor(() => expect(location()).toBe("/games/public"));
    });

    it("stays when leaving fails", async () => {
      const user = userEvent.setup({ delay: null });
      m.leave.mockResolvedValue(false);
      renderLobby();

      await user.click(screen.getByRole("button", { name: "Abandonar Sala" }));
      await user.click(screen.getByRole("button", { name: "Huir cobardemente" }));

      expect(m.leave).toHaveBeenCalledTimes(1);
      await Promise.resolve();
      expect(location()).toBe("/lobby/5");
    });

    it("cancels from the modal", async () => {
      const user = userEvent.setup({ delay: null });
      renderLobby();
      await user.click(screen.getByRole("button", { name: "Abandonar Sala" }));
      await user.click(screen.getByRole("button", { name: "Quedarme" }));
      expect(m.leave).not.toHaveBeenCalled();
      expect(screen.queryByRole("heading", { name: "¿Abandonar el golpe?" })).not.toBeInTheDocument();
    });

    it("disables the leave button while leaving", () => {
      m.hook.leaving = true;
      renderLobby();
      expect(screen.getByRole("button", { name: "Abandonar Sala" })).toBeDisabled();
    });
  });

  it("goes home when kicked", () => {
    m.hook.kicked = true;
    renderLobby();
    expect(location()).toBe("/home");
  });

  it("goes to the game when it starts", () => {
    m.hook.gameStarted = true;
    renderLobby();
    expect(location()).toBe("/game/5");
  });

  describe("private code", () => {
    it("is not shown for public rooms", () => {
      renderLobby();
      expect(screen.queryByText("Contraseña de acceso:")).not.toBeInTheDocument();
    });

    it("copies the code and resets the label after 2 seconds", () => {
      vi.useFakeTimers();
      const writeText = vi.fn().mockResolvedValue(undefined);
      Object.defineProperty(navigator, "clipboard", { value: { writeText }, configurable: true });
      m.hook.lobby = lobbyData({ esPrivada: true, codigo: "ABCDEFGHIJ" });
      renderLobby();

      expect(screen.getByText(/\(Privada\)/)).toBeInTheDocument();
      expect(screen.getByText("ABCDEFGHIJ")).toBeInTheDocument();

      fireEvent.click(screen.getByRole("button", { name: "Copiar" }));
      expect(writeText).toHaveBeenCalledWith("ABCDEFGHIJ");
      expect(screen.getByRole("button", { name: "¡Copiado!" })).toBeInTheDocument();

      act(() => {
        vi.advanceTimersByTime(1999);
      });
      expect(screen.getByRole("button", { name: "¡Copiado!" })).toBeInTheDocument();

      act(() => {
        vi.advanceTimersByTime(1);
      });
      expect(screen.getByRole("button", { name: "Copiar" })).toBeInTheDocument();
    });
  });
});
