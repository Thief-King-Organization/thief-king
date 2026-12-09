import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useGameChatNotification } from "./useGameChatNotification";
import { useBackgroundMusic } from "../../useBackgroundMusic";

vi.mock("../../useBackgroundMusic", () => ({ useBackgroundMusic: vi.fn() }));

class FakeAudio {
  static instances: FakeAudio[] = [];
  static playImpl: () => Promise<void> = () => Promise.resolve();
  src: string;
  currentTime = 5;
  volume = 1;
  play = vi.fn(() => FakeAudio.playImpl());
  constructor(src: string) {
    this.src = src;
    FakeAudio.instances.push(this);
  }
}

let duck: ReturnType<typeof vi.fn>;
let restore: ReturnType<typeof vi.fn>;

function mockMusic(overrides: { masterVolume?: number; isMuted?: boolean } = {}) {
  vi.mocked(useBackgroundMusic).mockReturnValue({
    masterVolume: 0.5,
    isMuted: false,
    duck,
    restore,
    ...overrides,
  } as unknown as ReturnType<typeof useBackgroundMusic>);
}

describe("useGameChatNotification", () => {
  beforeEach(() => {
    vi.useFakeTimers();
    FakeAudio.instances = [];
    FakeAudio.playImpl = () => Promise.resolve();
    vi.stubGlobal("Audio", FakeAudio);
    duck = vi.fn();
    restore = vi.fn();
    mockMusic();
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  it("starts with no unread messages and loads the notification sound", () => {
    const { result } = renderHook(() => useGameChatNotification());

    expect(result.current.unreadCount).toBe(0);
    expect(result.current.getUnreadLabel()).toBe("0");
    expect(FakeAudio.instances).toHaveLength(1);
    expect(FakeAudio.instances[0].src).toBe("/sounds/effects/chat_notification.wav");
  });

  it("counts a new message, plays the sound from the start and ducks the music for 1s", async () => {
    const { result } = renderHook(() => useGameChatNotification());
    const audio = FakeAudio.instances[0];

    await act(async () => result.current.notifyNewMessage());

    expect(result.current.unreadCount).toBe(1);
    expect(result.current.getUnreadLabel()).toBe("1");
    expect(duck).toHaveBeenCalledTimes(1);
    expect(audio.currentTime).toBe(0);
    expect(audio.volume).toBeCloseTo(0.5 * 0.08);
    expect(audio.play).toHaveBeenCalledTimes(1);

    act(() => vi.advanceTimersByTime(999));
    expect(restore).not.toHaveBeenCalled();
    act(() => vi.advanceTimersByTime(1));
    expect(restore).toHaveBeenCalledTimes(1);
  });

  it("plays at zero volume when muted", async () => {
    mockMusic({ isMuted: true });
    const { result } = renderHook(() => useGameChatNotification());

    await act(async () => result.current.notifyNewMessage());

    expect(FakeAudio.instances[0].volume).toBe(0);
    expect(FakeAudio.instances[0].play).toHaveBeenCalledTimes(1);
  });

  it("logs when the sound cannot be played but still counts the message", async () => {
    const error = new Error("blocked");
    FakeAudio.playImpl = () => Promise.reject(error);
    const consoleError = vi.spyOn(console, "error").mockImplementation(() => {});
    const { result } = renderHook(() => useGameChatNotification());

    await act(async () => result.current.notifyNewMessage());

    expect(result.current.unreadCount).toBe(1);
    expect(consoleError).toHaveBeenCalledWith("No se pudo reproducir el sonido:", error);
  });

  it("labels up to 99 unread messages exactly and caps the count at 100 shown as +99", async () => {
    const { result } = renderHook(() => useGameChatNotification());

    await act(async () => {
      for (let i = 0; i < 99; i++) result.current.notifyNewMessage();
    });
    expect(result.current.unreadCount).toBe(99);
    expect(result.current.getUnreadLabel()).toBe("99");

    await act(async () => {
      result.current.notifyNewMessage();
      result.current.notifyNewMessage();
    });
    expect(result.current.unreadCount).toBe(100);
    expect(result.current.getUnreadLabel()).toBe("+99");
  });

  it("resetUnreadCount sets the count back to zero", async () => {
    const { result } = renderHook(() => useGameChatNotification());
    await act(async () => result.current.notifyNewMessage());

    act(() => result.current.resetUnreadCount());

    expect(result.current.unreadCount).toBe(0);
    expect(result.current.getUnreadLabel()).toBe("0");
  });
});
