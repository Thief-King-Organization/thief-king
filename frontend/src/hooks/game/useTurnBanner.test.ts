import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useTurnBanner } from "./useTurnBanner";
import { useSoundEffect } from "../useSoundEffect";
import { SFX, SFX_VOLUME } from "../../constants/sounds";
import type { PlayerTableStateDTO } from "../../services/game";

vi.mock("../useSoundEffect", () => ({ useSoundEffect: vi.fn() }));

type Params = Parameters<typeof useTurnBanner>[0];

function player(index: number, esYo = false): PlayerTableStateDTO {
  return {
    jugadorId: index,
    alias: `p${index}`,
    jugadorIndex: index,
    cartasRestantes: 3,
    bazasGanadas: 0,
    apuesta: 1,
    esYo,
    esTurno: true,
    cartaEnMesa: null,
  };
}

const other = player(1);
const mine = player(0, true);

let playSound: ReturnType<typeof vi.fn>;

function renderBanner(initial: Params) {
  return renderHook((p: Params) => useTurnBanner(p), { initialProps: initial });
}

describe("useTurnBanner", () => {
  beforeEach(() => {
    vi.useFakeTimers();
    playSound = vi.fn();
    vi.mocked(useSoundEffect).mockReturnValue({ play: playSound } as unknown as ReturnType<
      typeof useSoundEffect
    >);
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("uses the turn notification sound with suppressed play errors", () => {
    renderBanner({ activePlayer: null, isGameplayPhase: false, turnKey: null });

    expect(useSoundEffect).toHaveBeenCalledWith({
      src: SFX.TURN_NOTIFICATION,
      volume: SFX_VOLUME.TURN_NOTIFICATION,
      suppressPlayErrors: true,
    });
  });

  it("shows nothing outside the gameplay phase", () => {
    const { result } = renderBanner({ activePlayer: other, isGameplayPhase: false, turnKey: "1-1" });

    expect(result.current).toBeNull();
    expect(playSound).not.toHaveBeenCalled();
  });

  it.each<[string, Params]>([
    ["no active player", { activePlayer: null, isGameplayPhase: true, turnKey: "1-1" }],
    ["no turn key", { activePlayer: other, isGameplayPhase: true, turnKey: null }],
  ])("shows nothing with %s", (_label, p) => {
    const { result } = renderBanner(p);

    expect(result.current).toBeNull();
  });

  it("shows another player's turn for 2000ms without sound", () => {
    const { result } = renderBanner({ activePlayer: other, isGameplayPhase: true, turnKey: "1-1" });

    expect(result.current).toBe(other);
    expect(playSound).not.toHaveBeenCalled();

    act(() => vi.advanceTimersByTime(1999));
    expect(result.current).toBe(other);

    act(() => vi.advanceTimersByTime(1));
    expect(result.current).toBeNull();
  });

  it("plays the notification sound when it is my turn", () => {
    const { result } = renderBanner({ activePlayer: mine, isGameplayPhase: true, turnKey: "1-1" });

    expect(result.current).toBe(mine);
    expect(playSound).toHaveBeenCalledTimes(1);
  });

  it("does not show the same turn key twice", () => {
    const { result, rerender } = renderBanner({ activePlayer: mine, isGameplayPhase: true, turnKey: "1-1" });
    act(() => vi.advanceTimersByTime(2000));

    rerender({ activePlayer: { ...mine }, isGameplayPhase: true, turnKey: "1-1" });

    expect(result.current).toBeNull();
    expect(playSound).toHaveBeenCalledTimes(1);
  });

  it("a new turn key replaces the banner and restarts the 2000ms timer", () => {
    const { result, rerender } = renderBanner({ activePlayer: other, isGameplayPhase: true, turnKey: "1-1" });
    act(() => vi.advanceTimersByTime(1500));

    rerender({ activePlayer: mine, isGameplayPhase: true, turnKey: "1-2" });
    expect(result.current).toBe(mine);
    expect(playSound).toHaveBeenCalledTimes(1);

    act(() => vi.advanceTimersByTime(1500));
    expect(result.current).toBe(mine);

    act(() => vi.advanceTimersByTime(500));
    expect(result.current).toBeNull();
  });

  it("leaving gameplay hides the banner and allows the same key to show again later", () => {
    const { result, rerender } = renderBanner({ activePlayer: other, isGameplayPhase: true, turnKey: "1-1" });

    rerender({ activePlayer: other, isGameplayPhase: false, turnKey: "1-1" });
    expect(result.current).toBeNull();

    rerender({ activePlayer: other, isGameplayPhase: true, turnKey: "1-1" });
    expect(result.current).toBe(other);

    act(() => vi.advanceTimersByTime(2000));
    expect(result.current).toBeNull();
  });
});
