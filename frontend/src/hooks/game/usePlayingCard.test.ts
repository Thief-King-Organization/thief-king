import { act, renderHook } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { usePlayingCard } from "./usePlayingCard";
import { useSoundEffect } from "../useSoundEffect";
import { SFX, SFX_VOLUME } from "../../constants/sounds";
import type { CardDTO, PlayerTableStateDTO, TableStateDTO } from "../../services/game";

vi.mock("../useSoundEffect", () => ({ useSoundEffect: vi.fn() }));

type Params = Parameters<typeof usePlayingCard>[0];
type PlayFn = (cardId: number, mode?: "HUIDA" | "LADRON") => Promise<void>;

const normalCard: CardDTO = {
  id: 1,
  tipoId: "N5",
  categoria: "NUMERO",
  palo: "OROS",
  numero: 5,
  descripcion: null,
};
const gataCard: CardDTO = {
  id: 2,
  tipoId: "GL",
  categoria: "GATA_LADRONA",
  palo: null,
  numero: null,
  descripcion: null,
};

function me(esTurno: boolean): PlayerTableStateDTO {
  return {
    jugadorId: 10,
    alias: "yo",
    jugadorIndex: 0,
    cartasRestantes: 2,
    bazasGanadas: 0,
    apuesta: 1,
    esYo: true,
    esTurno,
    cartaEnMesa: null,
  };
}

const state = { gameId: 1, ronda: 2 } as TableStateDTO;

let playSound: ReturnType<typeof vi.fn>;
let playCardAction: ReturnType<typeof vi.fn<PlayFn>>;

function params(overrides: Partial<Params> = {}): Params {
  return {
    tableState: state,
    me: me(true),
    isGameplayPhase: true,
    submittingPlayCard: false,
    playCardAction,
    ...overrides,
  };
}

function renderPlaying(initial: Partial<Params> = {}) {
  return renderHook((p: Params) => usePlayingCard(p), { initialProps: params(initial) });
}

describe("usePlayingCard", () => {
  beforeEach(() => {
    playSound = vi.fn();
    vi.mocked(useSoundEffect).mockReturnValue({ play: playSound } as unknown as ReturnType<
      typeof useSoundEffect
    >);
    playCardAction = vi.fn<PlayFn>().mockResolvedValue(undefined);
  });

  it("uses the play-card sound effect", () => {
    renderPlaying();

    expect(useSoundEffect).toHaveBeenCalledWith({
      src: SFX.PLAY_CARD,
      volume: SFX_VOLUME.PLAY_CARD,
    });
  });

  it("starts without selection, error or gata ladrona mode", () => {
    const { result } = renderPlaying();

    expect(result.current.selectedCard).toBeNull();
    expect(result.current.playError).toBeNull();
    expect(result.current.gataLadronaMode).toBeNull();
  });

  describe("isMyPlayTurn / canPlayCard", () => {
    it("are true during gameplay on my turn", () => {
      const { result } = renderPlaying();

      expect(result.current.isMyPlayTurn).toBe(true);
      expect(result.current.canPlayCard).toBe(true);
    });

    it("isMyPlayTurn stays true while a play is in flight, but canPlayCard is false", () => {
      const { result } = renderPlaying({ submittingPlayCard: true });

      expect(result.current.isMyPlayTurn).toBe(true);
      expect(result.current.canPlayCard).toBe(false);
    });

    it.each<[string, Partial<Params>]>([
      ["there is no table state", { tableState: null }],
      ["it is not the gameplay phase", { isGameplayPhase: false }],
      ["I am unknown", { me: null }],
      ["it is not my turn", { me: me(false) }],
    ])("are false when %s", (_label, overrides) => {
      const { result } = renderPlaying(overrides);

      expect(result.current.isMyPlayTurn).toBe(false);
      expect(result.current.canPlayCard).toBe(false);
    });
  });

  describe("selection", () => {
    it("selectCard selects the card and clears the error", async () => {
      const { result } = renderPlaying();
      act(() => result.current.selectCard(gataCard));
      await act(async () => {
        await result.current.confirmPlayCard();
      });
      expect(result.current.playError).not.toBeNull();

      act(() => result.current.selectCard(normalCard));

      expect(result.current.selectedCard).toBe(normalCard);
      expect(result.current.playError).toBeNull();
    });

    it("cancelSelectedCard clears the card and the gata ladrona mode", () => {
      const { result } = renderPlaying();
      act(() => {
        result.current.selectCard(gataCard);
        result.current.setGataLadronaMode("HUIDA");
      });

      act(() => result.current.cancelSelectedCard());

      expect(result.current.selectedCard).toBeNull();
      expect(result.current.gataLadronaMode).toBeNull();
    });
  });

  describe("confirmPlayCard", () => {
    it("does nothing without a selected card", async () => {
      const { result } = renderPlaying();

      await act(async () => {
        await result.current.confirmPlayCard();
      });

      expect(playCardAction).not.toHaveBeenCalled();
      expect(playSound).not.toHaveBeenCalled();
    });

    it("plays a normal card without mode, plays the sound and clears the selection", async () => {
      const { result } = renderPlaying();
      act(() => {
        result.current.selectCard(normalCard);
        result.current.setGataLadronaMode("LADRON");
      });

      await act(async () => {
        await result.current.confirmPlayCard();
      });

      expect(playSound).toHaveBeenCalledTimes(1);
      expect(playCardAction).toHaveBeenCalledWith(1, undefined);
      expect(result.current.selectedCard).toBeNull();
      expect(result.current.gataLadronaMode).toBeNull();
      expect(result.current.playError).toBeNull();
    });

    it("requires a mode for the gata ladrona and does not play it", async () => {
      const { result } = renderPlaying();
      act(() => result.current.selectCard(gataCard));

      await act(async () => {
        await result.current.confirmPlayCard();
      });

      expect(result.current.playError).toBe("Elige si la Gata Ladrona actúa como Huida o Ladrón");
      expect(playCardAction).not.toHaveBeenCalled();
      expect(playSound).not.toHaveBeenCalled();
      expect(result.current.selectedCard).toBe(gataCard);
    });

    it("plays the gata ladrona with the chosen mode", async () => {
      const { result } = renderPlaying();
      act(() => {
        result.current.selectCard(gataCard);
        result.current.setGataLadronaMode("LADRON");
      });

      await act(async () => {
        await result.current.confirmPlayCard();
      });

      expect(playCardAction).toHaveBeenCalledWith(2, "LADRON");
      expect(result.current.selectedCard).toBeNull();
      expect(result.current.gataLadronaMode).toBeNull();
    });

    it("keeps the selection and exposes the error message on failure", async () => {
      playCardAction.mockRejectedValue(new Error("No es tu turno"));
      const { result } = renderPlaying();
      act(() => result.current.selectCard(normalCard));

      await act(async () => {
        await result.current.confirmPlayCard();
      });

      expect(result.current.playError).toBe("No es tu turno");
      expect(result.current.selectedCard).toBe(normalCard);
    });

    it("uses a default message for non-Error failures", async () => {
      playCardAction.mockRejectedValue({});
      const { result } = renderPlaying();
      act(() => result.current.selectCard(normalCard));

      await act(async () => {
        await result.current.confirmPlayCard();
      });

      expect(result.current.playError).toBe("No se pudo jugar la carta");
    });
  });

  describe("turn transitions", () => {
    it("clears the selected card and gata ladrona mode when my turn ends", () => {
      const { result, rerender } = renderPlaying();
      act(() => {
        result.current.selectCard(gataCard);
        result.current.setGataLadronaMode("HUIDA");
      });

      rerender(params({ me: me(false) }));

      expect(result.current.selectedCard).toBeNull();
      expect(result.current.gataLadronaMode).toBeNull();
    });

    it("keeps the selection while a play is in flight on my turn", () => {
      const { result, rerender } = renderPlaying();
      act(() => result.current.selectCard(normalCard));

      rerender(params({ submittingPlayCard: true }));

      expect(result.current.selectedCard).toBe(normalCard);
    });

    it("clears the previous error when my turn starts", async () => {
      playCardAction.mockRejectedValue(new Error("fail"));
      const { result, rerender } = renderPlaying();
      act(() => result.current.selectCard(normalCard));
      await act(async () => {
        await result.current.confirmPlayCard();
      });

      rerender(params({ me: me(false) }));
      expect(result.current.playError).toBe("fail");

      rerender(params({ me: me(true) }));
      expect(result.current.playError).toBeNull();
    });
  });
});
