import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { Client } from "@stomp/stompjs";
import { useGameChat, type ChatMessage } from "./useGameChat";
import { useBackgroundMusic } from "../../useBackgroundMusic";

vi.mock("../../useBackgroundMusic", () => ({ useBackgroundMusic: vi.fn() }));

class FakeAudio {
  static instances: FakeAudio[] = [];
  currentTime = 0;
  volume = 1;
  play = vi.fn(() => Promise.resolve());
  constructor() {
    FakeAudio.instances.push(this);
  }
}

type FrameHandler = (frame: { body: string }) => void;

type FakeStomp = {
  connected: boolean;
  subscribe: ReturnType<typeof vi.fn>;
  publish: ReturnType<typeof vi.fn>;
  unsubscribe: ReturnType<typeof vi.fn>;
  handler: () => FrameHandler;
};

const GAME_ID = 7;
const ALIAS = "yo";

function makeStomp(connected = true): FakeStomp {
  let current: FrameHandler | null = null;
  const unsubscribe = vi.fn();
  return {
    connected,
    unsubscribe,
    subscribe: vi.fn((_dest: string, handler: FrameHandler) => {
      current = handler;
      return { unsubscribe };
    }),
    publish: vi.fn(),
    handler: () => {
      if (!current) throw new Error("not subscribed");
      return current;
    },
  };
}

type Params = Parameters<typeof useGameChat>[0];

function renderChat(stomp: FakeStomp | null) {
  return renderHook((p: Params) => useGameChat(p), {
    initialProps: { gameId: GAME_ID, alias: ALIAS, stompClient: stomp as unknown as Client | null },
  });
}

function receive(stomp: FakeStomp, message: Partial<ChatMessage>) {
  act(() => {
    stomp.handler()({ body: JSON.stringify({ gameId: GAME_ID, alias: "otro", message: "hola", ...message }) });
  });
}

describe("useGameChat", () => {
  beforeEach(() => {
    vi.useFakeTimers();
    FakeAudio.instances = [];
    vi.stubGlobal("Audio", FakeAudio);
    vi.mocked(useBackgroundMusic).mockReturnValue({
      masterVolume: 1,
      isMuted: false,
      duck: vi.fn(),
      restore: vi.fn(),
    } as unknown as ReturnType<typeof useBackgroundMusic>);
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  it("starts closed and empty, exposing the max message length", () => {
    const { result } = renderChat(makeStomp());

    expect(result.current.messages).toEqual([]);
    expect(result.current.input).toBe("");
    expect(result.current.isOpen).toBe(false);
    expect(result.current.isClosing).toBe(false);
    expect(result.current.unreadCount).toBe(0);
    expect(result.current.isConnected).toBe(true);
    expect(result.current.maxMessageLength).toBe(255);
  });

  describe("connection", () => {
    it.each<[string, FakeStomp | null]>([
      ["no client", null],
      ["a disconnected client", makeStomp(false)],
    ])("does not subscribe nor send with %s", (_label, stomp) => {
      const { result } = renderChat(stomp);
      act(() => result.current.setInput("hola"));
      act(() => result.current.sendMessage());

      expect(result.current.isConnected).toBe(false);
      expect(stomp?.subscribe ?? vi.fn()).not.toHaveBeenCalled();
      expect(stomp?.publish ?? vi.fn()).not.toHaveBeenCalled();
      expect(result.current.input).toBe("hola");
    });

    it("subscribes to the game chat topic and unsubscribes on unmount", () => {
      const stomp = makeStomp();
      const { unmount } = renderChat(stomp);

      expect(stomp.subscribe).toHaveBeenCalledWith(`/topic/game/${GAME_ID}/chat`, expect.any(Function));

      unmount();
      expect(stomp.unsubscribe).toHaveBeenCalled();
    });
  });

  describe("receiving messages", () => {
    it("appends incoming messages in order", () => {
      const stomp = makeStomp();
      const { result } = renderChat(stomp);

      receive(stomp, { message: "uno" });
      receive(stomp, { message: "dos", alias: ALIAS });

      expect(result.current.messages.map((m) => m.message)).toEqual(["uno", "dos"]);
      expect(result.current.messages[0]).toEqual({ gameId: GAME_ID, alias: "otro", message: "uno" });
    });

    it("counts messages from others as unread while the chat is closed", () => {
      const stomp = makeStomp();
      const { result } = renderChat(stomp);

      receive(stomp, {});
      receive(stomp, {});

      expect(result.current.unreadCount).toBe(2);
      expect(result.current.getUnreadLabel()).toBe("2");
      expect(FakeAudio.instances[0].play).toHaveBeenCalledTimes(2);
    });

    it("does not count my own messages as unread", () => {
      const stomp = makeStomp();
      const { result } = renderChat(stomp);

      receive(stomp, { alias: ALIAS });

      expect(result.current.unreadCount).toBe(0);
      expect(FakeAudio.instances[0].play).not.toHaveBeenCalled();
    });

    it("opening the chat resets unread messages and messages received while open are not counted", () => {
      const stomp = makeStomp();
      const { result } = renderChat(stomp);
      receive(stomp, {});

      act(() => result.current.openChat());
      expect(result.current.isOpen).toBe(true);
      expect(result.current.unreadCount).toBe(0);

      receive(stomp, {});
      expect(result.current.unreadCount).toBe(0);
      expect(result.current.messages).toHaveLength(2);
    });
  });

  describe("sendMessage", () => {
    it("publishes the trimmed message and clears the input", () => {
      const stomp = makeStomp();
      const { result } = renderChat(stomp);
      act(() => result.current.setInput("  hola  "));

      act(() => result.current.sendMessage());

      expect(stomp.publish).toHaveBeenCalledWith({
        destination: `/app/game/${GAME_ID}/chat`,
        body: JSON.stringify({ gameId: GAME_ID, alias: ALIAS, message: "hola" }),
      });
      expect(result.current.input).toBe("");
    });

    it.each([
      ["empty", ""],
      ["whitespace only", "   "],
      ["longer than 255 characters", "a".repeat(256)],
    ])("does not send a %s message", (_label, text) => {
      const stomp = makeStomp();
      const { result } = renderChat(stomp);
      act(() => result.current.setInput(text));

      act(() => result.current.sendMessage());

      expect(stomp.publish).not.toHaveBeenCalled();
      expect(result.current.input).toBe(text);
    });

    it("sends a message of exactly 255 characters", () => {
      const stomp = makeStomp();
      const { result } = renderChat(stomp);
      act(() => result.current.setInput("a".repeat(255)));

      act(() => result.current.sendMessage());

      expect(stomp.publish).toHaveBeenCalledTimes(1);
    });
  });

  describe("open / close", () => {
    it("closeChat animates for 180ms before closing", () => {
      const { result } = renderChat(makeStomp());
      act(() => result.current.openChat());

      act(() => result.current.closeChat());
      expect(result.current.isClosing).toBe(true);
      expect(result.current.isOpen).toBe(true);

      act(() => vi.advanceTimersByTime(179));
      expect(result.current.isOpen).toBe(true);

      act(() => vi.advanceTimersByTime(1));
      expect(result.current.isOpen).toBe(false);
      expect(result.current.isClosing).toBe(false);
    });
  });

  describe("auto scroll", () => {
    function attachRefs(result: { current: ReturnType<typeof useGameChat> }) {
      const end = document.createElement("div");
      const scrollIntoView = vi.fn();
      end.scrollIntoView = scrollIntoView;
      const container = document.createElement("div");
      Object.defineProperty(container, "scrollHeight", { value: 1000, configurable: true });
      Object.defineProperty(container, "clientHeight", { value: 200, configurable: true });
      result.current.messagesEndRef.current = end;
      result.current.messagesContainerRef.current = container;
      return { scrollIntoView, container };
    }

    it("scrolls smoothly to the newest message while at the bottom", () => {
      const stomp = makeStomp();
      const { result } = renderChat(stomp);
      const { scrollIntoView } = attachRefs(result);

      receive(stomp, {});

      expect(scrollIntoView).toHaveBeenCalledWith({ behavior: "smooth" });
    });

    it("stops auto scrolling once the user scrolls 24px or more away from the bottom", () => {
      const stomp = makeStomp();
      const { result } = renderChat(stomp);
      const { scrollIntoView, container } = attachRefs(result);

      container.scrollTop = 776; // 24px from the bottom
      act(() => result.current.handleMessagesScroll());
      receive(stomp, {});
      expect(scrollIntoView).not.toHaveBeenCalled();

      container.scrollTop = 777; // 23px from the bottom
      act(() => result.current.handleMessagesScroll());
      receive(stomp, {});
      expect(scrollIntoView).toHaveBeenCalledWith({ behavior: "smooth" });
    });

    it("ignores scroll events without a container", () => {
      const { result } = renderChat(makeStomp());

      expect(() => act(() => result.current.handleMessagesScroll())).not.toThrow();
    });

    it("jumps to the bottom right after opening", () => {
      const { result } = renderChat(makeStomp());
      const { scrollIntoView } = attachRefs(result);

      act(() => result.current.openChat());
      expect(scrollIntoView).not.toHaveBeenCalledWith({ behavior: "auto" });

      act(() => vi.advanceTimersByTime(0));
      expect(scrollIntoView).toHaveBeenCalledWith({ behavior: "auto" });
    });
  });

  describe("formatRelativeTime", () => {
    const now = new Date("2026-01-01T12:00:00Z").getTime();
    const ago = (seconds: number) => new Date(now - seconds * 1000).toISOString();

    beforeEach(() => {
      vi.setSystemTime(now);
    });

    it.each<[string, string | undefined, string]>([
      ["no timestamp", undefined, ""],
      ["0s", ago(0), "ahora"],
      ["9s", ago(9), "ahora"],
      ["10s", ago(10), "hace unos segundos"],
      ["59s", ago(59), "hace unos segundos"],
      ["60s", ago(60), "hace 1 min"],
      ["119s", ago(119), "hace 1 min"],
      ["120s", ago(120), "hace 2 min"],
      ["59min", ago(59 * 60), "hace 59 min"],
      ["60min", ago(3600), "hace 1 h"],
      ["3h", ago(3 * 3600), "hace 3 h"],
    ])("formats %s", (_label, timestamp, expected) => {
      const { result } = renderChat(makeStomp());

      expect(result.current.formatRelativeTime(timestamp)).toBe(expected);
    });
  });
});
