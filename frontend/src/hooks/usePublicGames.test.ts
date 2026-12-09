import { act, renderHook, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { usePublicGames } from "./usePublicGames";
import { getPublicGames, type PublicGame } from "../services/games";
import { createStompClient } from "../realtime/stompClient";

vi.mock("../services/games", () => ({ getPublicGames: vi.fn() }));
vi.mock("../realtime/stompClient", () => ({ createStompClient: vi.fn() }));

type Handler = (msg: { body: string }) => void;

class FakeStompClient {
  onConnect?: () => void;
  onDisconnect?: () => void;
  onStompError?: () => void;
  handlers = new Map<string, Handler>();
  subscribe = vi.fn((dest: string, handler: Handler) => {
    this.handlers.set(dest, handler);
    return { unsubscribe: vi.fn() };
  });
  activate = vi.fn();
  deactivate = vi.fn(() => Promise.resolve());

  connect() {
    act(() => this.onConnect?.());
  }

  emit(dest: string, payload: unknown) {
    const handler = this.handlers.get(dest);
    if (!handler) throw new Error(`no subscription for ${dest}`);
    act(() => handler({ body: JSON.stringify(payload) }));
  }
}

const getPublicGamesMock = vi.mocked(getPublicGames);
const createStompClientMock = vi.mocked(createStompClient);

let clients: FakeStompClient[] = [];

function pg(id: number, jugadoresActuales = 1): PublicGame {
  return { id, maxJugadores: 4, numRondas: 3, jugadoresActuales, anfitrion: `host${id}` };
}

async function renderReady(snapshot: PublicGame[]) {
  getPublicGamesMock.mockResolvedValueOnce(snapshot);
  const hook = renderHook(() => usePublicGames());
  await waitFor(() => expect(hook.result.current.status).toBe("ready"));
  clients[0].connect();
  return hook;
}

describe("usePublicGames", () => {
  beforeEach(() => {
    clients = [];
    getPublicGamesMock.mockReset();
    createStompClientMock.mockReset();
    createStompClientMock.mockImplementation(() => {
      const c = new FakeStompClient();
      clients.push(c);
      return c as unknown as ReturnType<typeof createStompClient>;
    });
  });

  it("loads the snapshot: loading -> ready with the games", async () => {
    getPublicGamesMock.mockResolvedValueOnce([pg(1), pg(2)]);

    const { result } = renderHook(() => usePublicGames());

    expect(result.current.status).toBe("loading");
    expect(result.current.games).toEqual([]);
    expect(result.current.wsConnected).toBe(false);

    await waitFor(() => expect(result.current.status).toBe("ready"));
    expect(result.current.games).toEqual([pg(1), pg(2)]);
  });

  it("sets status error and logs when the snapshot fails", async () => {
    const consoleError = vi.spyOn(console, "error").mockImplementation(() => {});
    const err = new Error("down");
    getPublicGamesMock.mockRejectedValueOnce(err);

    const { result } = renderHook(() => usePublicGames());

    await waitFor(() => expect(result.current.status).toBe("error"));
    expect(result.current.games).toEqual([]);
    expect(consoleError).toHaveBeenCalledWith("Snapshot /api/games/public falló:", err);
  });

  it("activates the client and on connect marks wsConnected and subscribes to the three topics", async () => {
    getPublicGamesMock.mockResolvedValueOnce([]);
    const { result } = renderHook(() => usePublicGames());
    await waitFor(() => expect(result.current.status).toBe("ready"));

    expect(clients[0].activate).toHaveBeenCalledTimes(1);
    clients[0].connect();

    expect(result.current.wsConnected).toBe(true);
    expect(clients[0].subscribe.mock.calls.map((c) => c[0])).toEqual([
      "/topic/public-games/created",
      "/topic/public-games/updated",
      "/topic/public-games/removed",
    ]);
  });

  it("prepends created games and ignores duplicates by id", async () => {
    const { result } = await renderReady([pg(1)]);

    clients[0].emit("/topic/public-games/created", pg(2));
    expect(result.current.games).toEqual([pg(2), pg(1)]);

    clients[0].emit("/topic/public-games/created", pg(1, 3));
    expect(result.current.games).toEqual([pg(2), pg(1)]);
  });

  it("replaces updated games in place and ignores unknown ids", async () => {
    const { result } = await renderReady([pg(1), pg(2)]);

    clients[0].emit("/topic/public-games/updated", pg(2, 3));
    expect(result.current.games).toEqual([pg(1), pg(2, 3)]);

    clients[0].emit("/topic/public-games/updated", pg(9));
    expect(result.current.games).toEqual([pg(1), pg(2, 3)]);
  });

  it("removes games by the id in the payload", async () => {
    const { result } = await renderReady([pg(1), pg(2)]);

    clients[0].emit("/topic/public-games/removed", { id: 1 });
    expect(result.current.games).toEqual([pg(2)]);

    clients[0].emit("/topic/public-games/removed", { id: 42 });
    expect(result.current.games).toEqual([pg(2)]);
  });

  it.each(["onDisconnect", "onStompError"] as const)("marks wsConnected false on %s", async (event) => {
    const { result } = await renderReady([]);
    expect(result.current.wsConnected).toBe(true);

    act(() => clients[0][event]?.());

    expect(result.current.wsConnected).toBe(false);
  });

  it("deactivates on unmount, swallowing deactivate rejections, and ignores a late connect", async () => {
    getPublicGamesMock.mockResolvedValueOnce([]);
    const { result, unmount } = renderHook(() => usePublicGames());
    await waitFor(() => expect(result.current.status).toBe("ready"));
    const client = clients[0];
    client.deactivate.mockReturnValueOnce(Promise.reject(new Error("socket gone")));

    unmount();
    await Promise.resolve();

    expect(client.deactivate).toHaveBeenCalledTimes(1);
    client.onConnect?.();
    expect(client.subscribe).not.toHaveBeenCalled();
  });
});
