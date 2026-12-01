import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { BettingModal } from "./BettingModal";
import type { PlayerTableStateDTO } from "../../services/game";

function player(overrides: Partial<PlayerTableStateDTO> = {}): PlayerTableStateDTO {
  return {
    jugadorId: 1,
    alias: "ana",
    jugadorIndex: 0,
    cartasRestantes: 2,
    bazasGanadas: null,
    apuesta: null,
    esYo: true,
    esTurno: true,
    cartaEnMesa: null,
    ...overrides,
  };
}

const me = player();
const bea = player({ jugadorId: 2, alias: "bea", jugadorIndex: 1, esYo: false, esTurno: false, apuesta: 1 });

type Props = React.ComponentProps<typeof BettingModal>;

function renderModal(overrides: Partial<Props> = {}) {
  const props: Props = {
    roundNumber: 2,
    currentPlayer: me,
    me,
    isMyTurn: true,
    isLastPlayer: false,
    selectedBet: null,
    onSelectBet: vi.fn(),
    onConfirmBet: vi.fn(),
    isBetDisabled: () => false,
    submittingBet: false,
    myHand: [
      { id: 1, tipoId: "N5" },
      { id: 2, tipoId: "REY" },
    ],
    previousBet: null,
    nonValidBet: null,
    allPlayers: [me, bea],
    ...overrides,
  };
  render(<BettingModal {...props} />);
  return props;
}

const betButtons = () => screen.getAllByRole("button").filter((b) => /^\d+$/.test(b.textContent ?? ""));

describe("BettingModal", () => {
  it("shows the roster with 'Tú' for me and pending bets as a dash", () => {
    renderModal();
    expect(screen.getByText("Tú")).toBeInTheDocument();
    expect(screen.getByText("bea")).toBeInTheDocument();
    expect(screen.getByText("—")).toBeInTheDocument();
  });

  it("asks me to bet on my turn and shows my hand", () => {
    renderModal();
    expect(screen.getByText(/Es tu turno para apostar/)).toBeInTheDocument();
    expect(screen.getByAltText("Card N5")).toHaveAttribute("src", "/cards/N5.png");
    expect(screen.getByAltText("Card REY")).toBeInTheDocument();
  });

  it("names the player we are waiting for, with a fallback", () => {
    renderModal({ isMyTurn: false, currentPlayer: bea });
    expect(screen.getByText(/Esperando que el jugador/)).toHaveTextContent(
      "Esperando que el jugador bea haga su apuesta.",
    );
  });

  it("falls back to a generic name when there is no current player", () => {
    renderModal({ isMyTurn: false, currentPlayer: null });
    expect(screen.getByText(/Esperando que el jugador/)).toHaveTextContent(
      "Esperando que el jugador el jugador activo haga su apuesta.",
    );
  });

  it("offers one option per possible bet (0..round) and selects on click", async () => {
    const user = userEvent.setup({ delay: null });
    const props = renderModal({ roundNumber: 3 });
    expect(betButtons().map((b) => b.textContent)).toEqual(["0", "1", "2", "3"]);

    await user.click(screen.getByRole("button", { name: "2" }));
    expect(props.onSelectBet).toHaveBeenCalledWith(2);
  });

  it("disables the options rejected by isBetDisabled", () => {
    renderModal({ isBetDisabled: (bet) => bet === 1 });
    expect(screen.getByRole("button", { name: "0" })).toBeEnabled();
    expect(screen.getByRole("button", { name: "1" })).toBeDisabled();
  });

  it("disables every option and shows a pending confirm while submitting", () => {
    renderModal({ submittingBet: true, selectedBet: 1 });
    betButtons().forEach((b) => expect(b).toBeDisabled());
    expect(screen.getByRole("button", { name: "Confirmando..." })).toBeDisabled();
  });

  it("disables confirm without a selection", () => {
    renderModal();
    expect(screen.getByRole("button", { name: "Confirmar apuesta" })).toBeDisabled();
  });

  it("confirms the selected bet", async () => {
    const user = userEvent.setup({ delay: null });
    const props = renderModal({ selectedBet: 1 });
    await user.click(screen.getByRole("button", { name: "Confirmar apuesta" }));
    expect(props.onConfirmBet).toHaveBeenCalledTimes(1);
  });

  it("hides confirm when it is not my turn", () => {
    renderModal({ isMyTurn: false, currentPlayer: bea });
    expect(screen.queryByRole("button", { name: "Confirmar apuesta" })).not.toBeInTheDocument();
  });

  it("locks every option once I have bet", async () => {
    const user = userEvent.setup({ delay: null, pointerEventsCheck: 0 });
    const meWithBet = player({ apuesta: 1, esTurno: false });
    const props = renderModal({ me: meWithBet, isMyTurn: false, allPlayers: [meWithBet, bea] });

    betButtons().forEach((b) => expect(b).toBeDisabled());
    expect(screen.queryByRole("button", { name: "Confirmar apuesta" })).not.toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "0" }));
    expect(props.onSelectBet).not.toHaveBeenCalled();
  });

  it("explains the last-player restriction and labels the options", () => {
    renderModal({ isLastPlayer: true, nonValidBet: 1 });
    expect(screen.getByText(/Eres el último jugador/)).toHaveTextContent("distinta a 2");
    expect(
      screen.getAllByRole("button", { name: "No disponible: distinto a 1 para que total diferente a 2" }),
    ).toHaveLength(3);
  });

  it("does not show the restriction when there is no forbidden bet", () => {
    renderModal({ isLastPlayer: true, nonValidBet: null });
    expect(screen.queryByText(/Eres el último jugador/)).not.toBeInTheDocument();
  });

  it("shows the previous bet banner", () => {
    renderModal({ previousBet: { alias: "bea", amount: 2 } });
    expect(screen.getByText("bea apostó 2 bazas")).toBeInTheDocument();
  });
});
