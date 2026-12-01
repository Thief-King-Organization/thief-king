import { act, renderHook } from "@testing-library/react";
import type React from "react";
import { afterEach, beforeEach, describe, expect, it, vi, type Mock } from "vitest";
import { useSoundEffect } from "./useSoundEffect";
import { MusicContext, type MusicContextType } from "../context/MusicContext";

class FakeAudio {
  static instances: FakeAudio[] = [];
  static nextPlay: (() => Promise<void>) | null = null;
  src: string;
  volume = 1;
  paused = true;
  currentTime = 5;
  onended: (() => void) | null = null;
  play = vi.fn(() => {
    const custom = FakeAudio.nextPlay;
    FakeAudio.nextPlay = null;
    if (custom) return custom();
    this.paused = false;
    return Promise.resolve();
  });
  pause = vi.fn(() => {
    this.paused = true;
  });
  constructor(src: string) {
    this.src = src;
    FakeAudio.instances.push(this);
  }
}

let music: { duck: Mock<() => void>; restore: Mock<() => void> };

function makeWrapper(overrides: Partial<MusicContextType> = {}) {
  music = { duck: vi.fn<() => void>(), restore: vi.fn<() => void>() };
  const value: MusicContextType = {
    currentTrack: "menu",
    volume: 0.5,
    sfxVolume: 0.5,
    masterVolume: 0.8,
    isMuted: false,
    setTrack: vi.fn(),
    setVolume: vi.fn(),
    setSfxVolume: vi.fn(),
    setMasterVolume: vi.fn(),
    toggleMute: vi.fn(),
    duck: music.duck,
    restore: music.restore,
    ...overrides,
  };
  return ({ children }: { children: React.ReactNode }) => (
    <MusicContext.Provider value={value}>{children}</MusicContext.Provider>
  );
}

type Opts = Parameters<typeof useSoundEffect>[0];

function renderSfx(opts: Partial<Opts> = {}, ctx: Partial<MusicContextType> = {}) {
  return renderHook(() => useSoundEffect({ src: "sfx/a.mp3", volume: 0.5, ...opts }), {
    wrapper: makeWrapper(ctx),
  });
}

describe("useSoundEffect", () => {
  beforeEach(() => {
    FakeAudio.instances = [];
    FakeAudio.nextPlay = null;
    vi.stubGlobal("Audio", FakeAudio);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("plays a new Audio at master * sfx * volume and ducks the music", () => {
    const { result } = renderSfx();

    act(() => result.current.play());

    expect(FakeAudio.instances).toHaveLength(1);
    const audio = FakeAudio.instances[0];
    expect(audio.src).toBe("sfx/a.mp3");
    expect(audio.volume).toBeCloseTo(0.8 * 0.5 * 0.5);
    expect(audio.play).toHaveBeenCalledTimes(1);
    expect(music.duck).toHaveBeenCalledTimes(1);
    expect(music.restore).not.toHaveBeenCalled();
  });

  it("plays at volume 0 when muted", () => {
    const { result } = renderSfx({}, { isMuted: true });

    act(() => result.current.play());

    expect(FakeAudio.instances[0].volume).toBe(0);
  });

  it("restores the music once when the effect ends", () => {
    const { result } = renderSfx();
    act(() => result.current.play());
    const audio = FakeAudio.instances[0];

    act(() => audio.onended?.());
    act(() => audio.onended?.());

    expect(music.restore).toHaveBeenCalledTimes(1);
  });

  it("does not duck or restore when duck is false", () => {
    const { result } = renderSfx({ duck: false });
    act(() => result.current.play());

    act(() => FakeAudio.instances[0].onended?.());

    expect(music.duck).not.toHaveBeenCalled();
    expect(music.restore).not.toHaveBeenCalled();
  });

  it("replaying stops the previous sound, and the stale onended is ignored", () => {
    const { result } = renderSfx();
    act(() => result.current.play());
    const first = FakeAudio.instances[0];

    act(() => result.current.play());
    const second = FakeAudio.instances[1];

    expect(first.pause).toHaveBeenCalledTimes(1);
    expect(second.play).toHaveBeenCalledTimes(1);
    expect(music.duck).toHaveBeenCalledTimes(2);

    act(() => first.onended?.());
    expect(music.restore).not.toHaveBeenCalled();

    act(() => second.onended?.());
    expect(music.restore).toHaveBeenCalledTimes(1);
  });

  it("logs and restores the music when play() rejects", async () => {
    const consoleError = vi.spyOn(console, "error").mockImplementation(() => {});
    const err = new Error("decode");
    FakeAudio.nextPlay = () => Promise.reject(err);
    const { result } = renderSfx();

    await act(async () => result.current.play());

    expect(consoleError).toHaveBeenCalledWith("Failed to play sound effect:", err);
    expect(music.restore).toHaveBeenCalledTimes(1);
  });

  it("suppresses the NotAllowedError log when suppressPlayErrors is set, still restoring", async () => {
    const consoleError = vi.spyOn(console, "error").mockImplementation(() => {});
    FakeAudio.nextPlay = () => Promise.reject(new DOMException("blocked", "NotAllowedError"));
    const { result } = renderSfx({ suppressPlayErrors: true });

    await act(async () => result.current.play());

    expect(consoleError).not.toHaveBeenCalled();
    expect(music.restore).toHaveBeenCalledTimes(1);
  });

  it.each([
    ["NotAllowedError without suppressPlayErrors", false, () => new DOMException("blocked", "NotAllowedError")],
    ["another DOMException with suppressPlayErrors", true, () => new DOMException("nope", "AbortError")],
    ["a non-DOMException with suppressPlayErrors", true, () => new Error("NotAllowedError")],
  ])("still logs %s", async (_label, suppress, makeErr) => {
    const consoleError = vi.spyOn(console, "error").mockImplementation(() => {});
    const err = makeErr();
    FakeAudio.nextPlay = () => Promise.reject(err);
    const { result } = renderSfx({ suppressPlayErrors: suppress });

    await act(async () => result.current.play());

    expect(consoleError).toHaveBeenCalledWith("Failed to play sound effect:", err);
  });

  it("does not restore without ducking when play() rejects and duck is false", async () => {
    vi.spyOn(console, "error").mockImplementation(() => {});
    FakeAudio.nextPlay = () => Promise.reject(new Error("x"));
    const { result } = renderSfx({ duck: false });

    await act(async () => result.current.play());

    expect(music.restore).not.toHaveBeenCalled();
  });

  it("ignores a rejection from a sound that was already replaced", async () => {
    const consoleError = vi.spyOn(console, "error").mockImplementation(() => {});
    let rejectFirst!: (e: unknown) => void;
    FakeAudio.nextPlay = () => new Promise<void>((_res, rej) => (rejectFirst = rej));
    const { result } = renderSfx();
    act(() => result.current.play());
    act(() => result.current.play());

    await act(async () => rejectFirst(new Error("late")));

    expect(consoleError).not.toHaveBeenCalled();
    expect(music.restore).not.toHaveBeenCalled();
  });

  it("lets a still-playing sound finish on unmount", () => {
    const { result, unmount } = renderSfx();
    act(() => result.current.play());
    const audio = FakeAudio.instances[0];

    unmount();

    expect(audio.pause).not.toHaveBeenCalled();
    expect(audio.currentTime).toBe(5);
    expect(music.restore).not.toHaveBeenCalled();
  });

  it("stops, rewinds and restores a paused (not yet playing) sound on unmount", () => {
    FakeAudio.nextPlay = () => new Promise<void>(() => {});
    const { result, unmount } = renderSfx();
    act(() => result.current.play());
    const audio = FakeAudio.instances[0];
    expect(audio.paused).toBe(true);

    unmount();

    expect(audio.pause).toHaveBeenCalledTimes(1);
    expect(audio.currentTime).toBe(0);
    expect(music.restore).toHaveBeenCalledTimes(1);
  });

  it("does nothing on unmount when no sound was played", () => {
    const { unmount } = renderSfx();

    unmount();

    expect(music.restore).not.toHaveBeenCalled();
  });
});
