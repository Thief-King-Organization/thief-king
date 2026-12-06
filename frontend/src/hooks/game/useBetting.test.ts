import { act, renderHook } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { useBetting } from "./useBetting";
import type { PlayerTableStateDTO, TableStateDTO } from "../../services/game";

function player(index: number, overrides: Partial<PlayerTableStateDTO> = {}): PlayerTableStateDTO {
  return {
    jugadorId: index + 100,
    alias: `p${index}`,
    jugadorIndex: index,
    cartasRestantes: 3,
    bazasGanadas: null,
    apuesta: null,
    esYo: false,
    esTurno: false,
    cartaEnMesa: null,
    ...overrides,
  };
}

function table(ronda: number, jugadores: PlayerTableStateDTO[]): TableStateDTO {
  return {
    gameId: 1,
    ronda,
    numRondas: 10,
    faseRonda: "BETS",
    bazaActual: null,
    turnoJugadorIndex: null,
    liderJugadorIndex: null,
    jugadores,
    miMano: [],
    winningCard: null,
    winningPlayerAlias: null,
    winningPlayerIndex: null,
    lastPlayedCard: null,
    lastPlayedPlayerAlias: null,
    lastPlayedPlayerIndex: null,
  };
}

type Params = Parameters<typeof useBetting>[0];

const me = player(2, { esYo: true, esTurno: true });
const others = [player(0, { apuesta: 1 }), player(1, { apuesta: 0 })];
const players = [...others, me];
const state = table(3, players);

let makeBetAction: ReturnType<typeof vi.fn<(bet: number) => Promise<void>>>;

function params(overrides: Partial<Params> = {}): Params {
  return {
    tableState: state,
    orderedPlayers: players,
    me,
    isBettingPhase: true,
    isMyTurn: true,
    makeBetAction,
    ...overrides,
  };
}

function renderBetting(initial: Partial<Params> = {}) {
  return renderHook((p: Params) => useBetting(p), { initialProps: params(initial) });
}

describe("useBetting", () => {
  beforeEach(() => {
    makeBetAction = vi.fn<(bet: number) => Promise<void>>().mockResolvedValue(undefined);
  });

  it("starts with no selection, no error and no previous bet", () => {
    const { result } = renderBetting();

    expect(result.current.selectedBet).toBeNull();
    expect(result.current.betError).toBeNull();
    expect(result.current.previousBet).toBeNull();
  });

  describe("nonValidBet (last bettor rule)", () => {
    it("forbids the bet that would make total bets equal the round when I bet last", () => {
      const { result } = renderBetting();

      expect(result.current.nonValidBet).toBe(2);
      expect(result.current.isLastPlayer).toBe(true);
    });

    it("ignores inactive players when finding the last bettor and summing bets", () => {
      const inactive = player(3, { inactive: true, apuesta: null });
      const withInactive = [player(0, { apuesta: 1 }), player(4, { apuesta: 5, inactive: true }), me, inactive];

      const { result } = renderBetting({ orderedPlayers: withInactive });

      expect(result.current.nonValidBet).toBe(2);
    });

    it("is zero when previous bets already reach the round", () => {
      const full = [player(0, { apuesta: 2 }), player(1, { apuesta: 1 }), me];

      const { result } = renderBetting({ orderedPlayers: full });

      expect(result.current.nonValidBet).toBe(0);
    });

    it("is null when other players have not bet yet", () => {
      const { result } = renderBetting({
        orderedPlayers: [player(0, { apuesta: 1 }), player(1), me],
      });

      expect(result.current.nonValidBet).toBeNull();
      expect(result.current.isLastPlayer).toBe(false);
    });

    it("is null when the only player without a bet is someone else", () => {
      const { result } = renderBetting({
        orderedPlayers: [player(0, { apuesta: 1 }), player(1), { ...me, apuesta: 1 }],
      });

      expect(result.current.nonValidBet).toBeNull();
    });

    it.each<[string, Partial<Params>]>([
      ["there is no table state", { tableState: null }],
      ["it is not the betting phase", { isBettingPhase: false }],
      ["I am unknown", { me: null }],
      ["it is not my turn", { isMyTurn: false }],
    ])("is null when %s", (_label, overrides) => {
      const { result } = renderBetting(overrides);

      expect(result.current.nonValidBet).toBeNull();
      expect(result.current.isLastPlayer).toBe(false);
    });
  });

  describe("isBetDisabled", () => {
    it("disables every bet without table state", () => {
      const { result } = renderBetting({ tableState: null });

      expect(result.current.isBetDisabled(0)).toBe(true);
      expect(result.current.isBetDisabled(1)).toBe(true);
    });

    it("allows bets from 0 to the round number except the non-valid bet", () => {
      const { result } = renderBetting();

      expect(result.current.isBetDisabled(-1)).toBe(true);
      expect(result.current.isBetDisabled(0)).toBe(false);
      expect(result.current.isBetDisabled(1)).toBe(false);
      expect(result.current.isBetDisabled(2)).toBe(true);
      expect(result.current.isBetDisabled(3)).toBe(false);
      expect(result.current.isBetDisabled(4)).toBe(true);
    });

    it("allows the round number when I am not the last bettor", () => {
      const { result } = renderBetting({ isMyTurn: false });

      expect(result.current.isBetDisabled(2)).toBe(false);
      expect(result.current.isBetDisabled(3)).toBe(false);
    });
  });

  describe("handleConfirmBet", () => {
    it("does nothing without a selected bet", async () => {
      const { result } = renderBetting();

      await act(async () => {
        await result.current.handleConfirmBet();
      });

      expect(makeBetAction).not.toHaveBeenCalled();
      expect(result.current.betError).toBeNull();
    });

    it("sends the selected bet and clears the selection on success", async () => {
      const { result } = renderBetting();
      act(() => result.current.setSelectedBet(1));

      await act(async () => {
        await result.current.handleConfirmBet();
      });

      expect(makeBetAction).toHaveBeenCalledWith(1);
      expect(result.current.selectedBet).toBeNull();
      expect(result.current.betError).toBeNull();
    });

    it("keeps the selection and exposes the error message on failure", async () => {
      makeBetAction.mockRejectedValue(new Error("Apuesta no válida"));
      const { result } = renderBetting();
      act(() => result.current.setSelectedBet(0));

      await act(async () => {
        await result.current.handleConfirmBet();
      });

      expect(result.current.betError).toBe("Apuesta no válida");
      expect(result.current.selectedBet).toBe(0);
    });

    it("uses a default message for non-Error failures", async () => {
      makeBetAction.mockRejectedValue("nope");
      const { result } = renderBetting();
      act(() => result.current.setSelectedBet(1));

      await act(async () => {
        await result.current.handleConfirmBet();
      });

      expect(result.current.betError).toBe("No se pudo realizar la apuesta");
    });

    it("clears a previous error when retrying successfully", async () => {
      makeBetAction.mockRejectedValueOnce(new Error("fail"));
      const { result } = renderBetting();
      act(() => result.current.setSelectedBet(1));
      await act(async () => {
        await result.current.handleConfirmBet();
      });
      expect(result.current.betError).toBe("fail");

      await act(async () => {
        await result.current.handleConfirmBet();
      });

      expect(result.current.betError).toBeNull();
      expect(result.current.selectedBet).toBeNull();
    });
  });

  describe("turn transitions", () => {
    it("clears the selected bet when my turn ends", () => {
      const { result, rerender } = renderBetting();
      act(() => result.current.setSelectedBet(1));

      rerender(params({ isMyTurn: false }));

      expect(result.current.selectedBet).toBeNull();
    });

    it("keeps the selected bet while my turn continues", () => {
      const { result, rerender } = renderBetting();
      act(() => result.current.setSelectedBet(1));

      rerender(params({ isMyTurn: true }));

      expect(result.current.selectedBet).toBe(1);
    });

    it("clears the previous error when my turn starts", async () => {
      makeBetAction.mockRejectedValue(new Error("fail"));
      const { result, rerender } = renderBetting();
      act(() => result.current.setSelectedBet(1));
      await act(async () => {
        await result.current.handleConfirmBet();
      });

      rerender(params({ isMyTurn: false }));
      expect(result.current.betError).toBe("fail");

      rerender(params({ isMyTurn: true }));
      expect(result.current.betError).toBeNull();
    });
  });
});
