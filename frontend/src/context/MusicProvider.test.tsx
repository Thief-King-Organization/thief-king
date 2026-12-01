import { act, render, renderHook, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { MusicProvider } from "./MusicProvider";
import { useBackgroundMusic } from "../hooks/useBackgroundMusic";
import {
  CROSSFADE_MS,
  DEFAULT_MASTER_VOLUME,
  DEFAULT_SFX_VOLUME,
  DEFAULT_VOLUME,
  DUCK_LEVEL,
  LS_MASTER_VOLUME_KEY,
  LS_SFX_VOLUME_KEY,
  MIN_DUCK_MS,
  TRACKS,
} from "../constants/sounds";

const LS_VOLUME_KEY = "tk_music_volume";

class FakeAudio {
  static instances: FakeAudio[] = [];
  src: string;
  loop = false;
  preload = "";
  volume = 1;
  paused = true;
  currentTime = 0;
  play = vi.fn(() => {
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

function battle() {
  const a = FakeAudio.instances.find((i) => i.src === TRACKS.BATTLE);
  if (!a) throw new Error("battle audio not created");
  return a;
}

function piano() {
  const a = FakeAudio.instances.find((i) => i.src === TRACKS.PIANO);
  if (!a) throw new Error("piano audio not created");
  return a;
}

// Manual requestAnimationFrame queue so cross-fades are driven deterministically.
let rafQueue: Map<number, FrameRequestCallback>;
let nextRafId: number;
const cancelSpy = vi.fn((id: number) => {
  rafQueue.delete(id);
});

function runFrame(now: number) {
  const pending = [...rafQueue.entries()];
  rafQueue.clear();
  for (const [, cb] of pending) cb(now);
}

function renderMusic() {
  return renderHook(() => useBackgroundMusic(), { wrapper: MusicProvider });
}

/** Simulate the first user interaction so the autoplay gate opens. */
function interact() {
  act(() => {
    document.dispatchEvent(new MouseEvent("click"));
  });
}

describe("MusicProvider", () => {
  beforeEach(() => {
    FakeAudio.instances = [];
    rafQueue = new Map();
    nextRafId = 1;
    cancelSpy.mockClear();
    vi.stubGlobal("Audio", FakeAudio);
    vi.stubGlobal("requestAnimationFrame", (cb: FrameRequestCallback) => {
      const id = nextRafId++;
      rafQueue.set(id, cb);
      return id;
    });
    vi.stubGlobal("cancelAnimationFrame", cancelSpy);
    vi.spyOn(performance, "now").mockReturnValue(0);
  });

  afterEach(() => {
    vi.unstubAllGlobals();
    vi.useRealTimers();
  });

  it("renders its children", () => {
    render(
      <MusicProvider>
        <p>contenido</p>
      </MusicProvider>,
    );
    expect(screen.getByText("contenido")).toBeInTheDocument();
  });

  it("exposes defaults and creates looping battle (silent) and piano audio elements", () => {
    const { result } = renderMusic();

    expect(result.current.currentTrack).toBe("menu");
    expect(result.current.volume).toBe(DEFAULT_VOLUME);
    expect(result.current.sfxVolume).toBe(DEFAULT_SFX_VOLUME);
    expect(result.current.masterVolume).toBe(DEFAULT_MASTER_VOLUME);
    expect(result.current.isMuted).toBe(false);

    expect(battle()).toMatchObject({ loop: true, preload: "auto", volume: 0 });
    expect(piano()).toMatchObject({ loop: true, preload: "auto", volume: DEFAULT_MASTER_VOLUME * DEFAULT_VOLUME });
    expect(piano().play).not.toHaveBeenCalled();
  });

  it("loads valid stored volumes from localStorage", () => {
    localStorage.setItem(LS_VOLUME_KEY, "0.3");
    localStorage.setItem(LS_SFX_VOLUME_KEY, "0");
    localStorage.setItem(LS_MASTER_VOLUME_KEY, "1");

    const { result } = renderMusic();

    expect(result.current.volume).toBe(0.3);
    expect(result.current.sfxVolume).toBe(0);
    expect(result.current.masterVolume).toBe(1);
    expect(piano().volume).toBeCloseTo(0.3);
  });

  it.each(["abc", "-0.1", "1.5"])("falls back to defaults for invalid stored value %s", (stored) => {
    localStorage.setItem(LS_VOLUME_KEY, stored);
    localStorage.setItem(LS_SFX_VOLUME_KEY, stored);
    localStorage.setItem(LS_MASTER_VOLUME_KEY, stored);

    const { result } = renderMusic();

    expect(result.current.volume).toBe(DEFAULT_VOLUME);
    expect(result.current.sfxVolume).toBe(DEFAULT_SFX_VOLUME);
    expect(result.current.masterVolume).toBe(DEFAULT_MASTER_VOLUME);
  });

  it("falls back to defaults when localStorage throws", () => {
    vi.spyOn(Storage.prototype, "getItem").mockImplementation(() => {
      throw new Error("denied");
    });

    const { result } = renderMusic();

    expect(result.current.volume).toBe(DEFAULT_VOLUME);
    expect(result.current.sfxVolume).toBe(DEFAULT_SFX_VOLUME);
    expect(result.current.masterVolume).toBe(DEFAULT_MASTER_VOLUME);
  });

  describe("autoplay gate", () => {
    it("starts the piano on the first click and only once", async () => {
      const user = userEvent.setup();
      renderMusic();

      await user.click(document.body);
      await user.click(document.body);

      expect(piano().play).toHaveBeenCalledTimes(1);
      expect(piano().volume).toBe(DEFAULT_VOLUME);
    });

    it("starts the piano on the first keydown", async () => {
      const user = userEvent.setup();
      renderMusic();

      await user.keyboard("a");

      expect(piano().play).toHaveBeenCalledTimes(1);
    });

    it("starts silent when muted before the first interaction", () => {
      const { result } = renderMusic();
      act(() => result.current.toggleMute());

      interact();

      expect(piano().play).toHaveBeenCalledTimes(1);
      expect(piano().volume).toBe(0);
    });

    it("swallows a rejected autoplay", async () => {
      const { result } = renderMusic();
      piano().play.mockReturnValueOnce(Promise.reject(new DOMException("blocked", "NotAllowedError")));

      interact();
      await act(async () => {});

      expect(result.current.currentTrack).toBe("menu");
    });

    it("stops listening after unmount", () => {
      const { unmount } = renderMusic();
      const p = piano();
      unmount();

      document.dispatchEvent(new MouseEvent("click"));

      expect(p.play).not.toHaveBeenCalled();
    });
  });

  describe("volume setters", () => {
    it("setVolume clamps to [0,1], persists and applies master * volume to the current track", () => {
      const { result } = renderMusic();
      act(() => result.current.setMasterVolume(0.5));

      act(() => result.current.setVolume(0.4));
      expect(result.current.volume).toBe(0.4);
      expect(localStorage.getItem(LS_VOLUME_KEY)).toBe("0.4");
      expect(piano().volume).toBeCloseTo(0.2);

      act(() => result.current.setVolume(2));
      expect(result.current.volume).toBe(1);
      expect(localStorage.getItem(LS_VOLUME_KEY)).toBe("1");

      act(() => result.current.setVolume(-1));
      expect(result.current.volume).toBe(0);
      expect(localStorage.getItem(LS_VOLUME_KEY)).toBe("0");
      expect(piano().volume).toBe(0);
    });

    it("setVolume keeps the track silent while muted", () => {
      const { result } = renderMusic();
      act(() => result.current.toggleMute());

      act(() => result.current.setVolume(0.8));

      expect(result.current.volume).toBe(0.8);
      expect(piano().volume).toBe(0);
    });

    it("setSfxVolume clamps and persists without touching music", () => {
      const { result } = renderMusic();
      const before = piano().volume;

      act(() => result.current.setSfxVolume(0.25));
      expect(result.current.sfxVolume).toBe(0.25);
      expect(localStorage.getItem(LS_SFX_VOLUME_KEY)).toBe("0.25");

      act(() => result.current.setSfxVolume(5));
      expect(result.current.sfxVolume).toBe(1);
      act(() => result.current.setSfxVolume(-5));
      expect(result.current.sfxVolume).toBe(0);
      expect(localStorage.getItem(LS_SFX_VOLUME_KEY)).toBe("0");
      expect(piano().volume).toBe(before);
    });

    it("setMasterVolume clamps, persists and applies master * volume", () => {
      const { result } = renderMusic();

      act(() => result.current.setMasterVolume(0.5));
      expect(result.current.masterVolume).toBe(0.5);
      expect(localStorage.getItem(LS_MASTER_VOLUME_KEY)).toBe("0.5");
      expect(piano().volume).toBeCloseTo(0.25);

      act(() => result.current.setMasterVolume(3));
      expect(result.current.masterVolume).toBe(1);
      act(() => result.current.setMasterVolume(-3));
      expect(result.current.masterVolume).toBe(0);
      expect(piano().volume).toBe(0);
    });

    it("ignores localStorage write failures but still updates state", () => {
      vi.spyOn(Storage.prototype, "setItem").mockImplementation(() => {
        throw new Error("quota");
      });
      const { result } = renderMusic();

      act(() => {
        result.current.setVolume(0.1);
        result.current.setSfxVolume(0.2);
        result.current.setMasterVolume(0.3);
      });

      expect(result.current.volume).toBe(0.1);
      expect(result.current.sfxVolume).toBe(0.2);
      expect(result.current.masterVolume).toBe(0.3);
    });
  });

  it("toggleMute silences the current track and restores master * volume", () => {
    const { result } = renderMusic();

    act(() => result.current.toggleMute());
    expect(result.current.isMuted).toBe(true);
    expect(piano().volume).toBe(0);

    act(() => result.current.toggleMute());
    expect(result.current.isMuted).toBe(false);
    expect(piano().volume).toBe(DEFAULT_VOLUME);
  });

  describe("duck / restore", () => {
    it("ducks to DUCK_LEVEL and restores after the last of nested ducks", () => {
      const { result } = renderMusic();

      act(() => result.current.duck());
      expect(piano().volume).toBeCloseTo(DEFAULT_VOLUME * DUCK_LEVEL);
      act(() => result.current.duck());

      act(() => result.current.restore());
      expect(piano().volume).toBeCloseTo(DEFAULT_VOLUME * DUCK_LEVEL);

      act(() => result.current.restore());
      expect(piano().volume).toBe(DEFAULT_VOLUME);
    });

    it("restore without a duck still applies the normal volume and never goes below zero ducks", () => {
      const { result } = renderMusic();
      act(() => result.current.restore());
      act(() => result.current.restore());
      expect(piano().volume).toBe(DEFAULT_VOLUME);

      act(() => result.current.duck());
      expect(piano().volume).toBeCloseTo(DEFAULT_VOLUME * DUCK_LEVEL);
      act(() => result.current.restore());
      expect(piano().volume).toBe(DEFAULT_VOLUME);
    });

    it("ducks to zero while muted", () => {
      const { result } = renderMusic();
      act(() => result.current.toggleMute());
      act(() => result.current.duck());
      expect(piano().volume).toBe(0);
    });

    it("does not apply volume changes to the track during the minimum duck window", () => {
      vi.useFakeTimers({ toFake: ["Date"] });
      vi.setSystemTime(0);
      const { result } = renderMusic();

      act(() => result.current.duck());
      const ducked = piano().volume;

      vi.setSystemTime(MIN_DUCK_MS - 1);
      act(() => result.current.setVolume(0.9));
      act(() => result.current.setMasterVolume(0.9));
      expect(piano().volume).toBe(ducked);
      expect(result.current.volume).toBe(0.9);

      vi.setSystemTime(MIN_DUCK_MS);
      act(() => result.current.setVolume(1));
      expect(piano().volume).toBeCloseTo(0.9);
    });
  });

  describe("setTrack", () => {
    it("is a no-op for the current track", () => {
      const { result } = renderMusic();

      act(() => result.current.setTrack("menu"));

      expect(result.current.currentTrack).toBe("menu");
      expect(battle().play).not.toHaveBeenCalled();
      expect(piano().pause).not.toHaveBeenCalled();
    });

    it("switches instantly (no fade) on the first play", () => {
      const { result } = renderMusic();

      act(() => result.current.setTrack("battle"));

      expect(result.current.currentTrack).toBe("battle");
      expect(piano().pause).toHaveBeenCalled();
      expect(piano().volume).toBe(0);
      expect(battle().play).toHaveBeenCalledTimes(1);
      expect(battle().volume).toBe(DEFAULT_VOLUME);
      expect(rafQueue.size).toBe(0);
    });

    it("switches instantly but silently when muted on the first play", () => {
      const { result } = renderMusic();
      act(() => result.current.toggleMute());

      act(() => result.current.setTrack("battle"));

      expect(battle().volume).toBe(0);
    });

    it("cross-fades over CROSSFADE_MS after music has started", () => {
      const { result } = renderMusic();
      interact();

      act(() => result.current.setTrack("battle"));

      expect(result.current.currentTrack).toBe("battle");
      expect(battle().play).toHaveBeenCalledTimes(1);
      expect(rafQueue.size).toBe(1);

      act(() => runFrame(CROSSFADE_MS / 2));
      expect(piano().volume).toBeCloseTo(DEFAULT_VOLUME / 2);
      expect(battle().volume).toBeCloseTo(DEFAULT_VOLUME / 2);
      expect(piano().pause).not.toHaveBeenCalled();
      expect(rafQueue.size).toBe(1);

      act(() => runFrame(CROSSFADE_MS));
      expect(piano().volume).toBe(0);
      expect(piano().pause).toHaveBeenCalled();
      expect(battle().volume).toBe(DEFAULT_VOLUME);
      expect(rafQueue.size).toBe(0);
    });

    it("a mute toggled mid-fade leaves the incoming track silent when the fade ends", () => {
      const { result } = renderMusic();
      interact();
      act(() => result.current.setTrack("battle"));

      act(() => result.current.toggleMute());
      act(() => runFrame(CROSSFADE_MS));

      expect(battle().volume).toBe(0);
    });

    it("interrupting a fade cancels the pending frame and fades back to the menu track", () => {
      const { result } = renderMusic();
      interact();
      act(() => result.current.setTrack("battle"));
      act(() => runFrame(CROSSFADE_MS / 2));
      const pendingId = [...rafQueue.keys()][0];

      act(() => result.current.setTrack("menu"));

      expect(cancelSpy).toHaveBeenCalledWith(pendingId);
      expect(result.current.currentTrack).toBe("menu");

      act(() => runFrame(CROSSFADE_MS));
      expect(piano().volume).toBe(DEFAULT_VOLUME);
      expect(battle().volume).toBe(0);
      expect(battle().paused).toBe(true);
      expect(rafQueue.size).toBe(0);
    });

    it("applies setVolume to the battle track once it is current", () => {
      const { result } = renderMusic();
      act(() => result.current.setTrack("battle"));

      act(() => result.current.setVolume(0.2));

      expect(battle().volume).toBeCloseTo(0.2);
    });
  });

  it("pauses both tracks and cancels a running fade on unmount", () => {
    const { result, unmount } = renderMusic();
    interact();
    act(() => result.current.setTrack("battle"));
    const b = battle();
    const p = piano();
    const pendingId = [...rafQueue.keys()][0];

    unmount();

    expect(cancelSpy).toHaveBeenCalledWith(pendingId);
    expect(b.pause).toHaveBeenCalled();
    expect(p.pause).toHaveBeenCalled();
  });
});
