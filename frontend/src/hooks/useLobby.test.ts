import { act, renderHook, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { useLobby } from "./useLobby";
import { getLobby, leaveLobby, startGame, type LobbyData } from "../services/lobby";
import { createStompClient } from "../realtime/stompClient";

vi.mock("../services/lobby", () => ({
  getLobby: vi.fn(),
  leaveLobby: vi.fn(),
  startGame: vi.fn(),
}));
vi.mock("../realtime/stompClient", () => ({ createStompClient: vi.fn() }));

type Handler = (msg: { body: string }) => void;

class FakeStompClient {
  onConnect?: () => void;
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

const getLobbyMock = vi.mocked(getLobby);
const leaveLobbyMock = vi.mocked(leaveLobby);
const startGameMock = vi.mocked(startGame);
const createStompClientMock = vi.mocked(createStompClient);

let clients: FakeStompClient[] = [];

function lobby(id: number, aliases: string[] = ["host"]): LobbyData {
  return {
    id,
    maxJugadores: 4,
    numRondas: 3,
    esPrivada: false,
    codigo: null,
    estado: "ESPERANDO",
    anfitrion: "host",
    jugadores: aliases.map((alias, i) => ({ alias, esAnfitrion: i === 0 })),
  };
}

async function renderLoaded(gameId = 5) {
  getLobbyMock.mockResolvedValueOnce(lobby(gameId));
  const hook = renderHook(({ id }) => useLobby(id), { initialProps: { id: gameId } });
  await waitFor(() => expect(hook.result.current.loading).toBe(false));
  return hook;
}

describe("useLobby", () => {
  beforeEach(() => {
    clients = [];
    getLobbyMock.mockReset();
    leaveLobbyMock.mockReset();
    startGameMock.mockReset();
    createStompClientMock.mockReset();
    createStompClientMock.mockImplementation(() => {
      const c = new FakeStompClient();
      clients.push(c);
      return c as unknown as ReturnType<typeof createStompClient>;
    });
  });

  it("starts loading, then exposes the fetched lobby with default flags", async () => {
    getLobbyMock.mockResolvedValueOnce(lobby(5));

    const { result } = renderHook(() => useLobby(5));

    expect(result.current.loading).toBe(true);
    expect(result.current.lobby).toBeNull();
    await waitFor(() => expect(result.current.loading).toBe(false));

    expect(getLobbyMock).toHaveBeenCalledWith(5);
    expect(result.current.lobby).toEqual(lobby(5));
    expect(result.current.error).toBeNull();
    expect(result.current.leaving).toBe(false);
    expect(result.current.kicked).toBe(false);
    expect(result.current.gameStarted).toBe(false);
  });

  it("sets an error and stops loading when the lobby fetch fails", async () => {
    getLobbyMock.mockRejectedValueOnce(new Error("x"));

    const { result } = renderHook(() => useLobby(5));

    await waitFor(() => expect(result.current.loading).toBe(false));
    expect(result.current.error).toBe("No se pudo cargar la sala.");
    expect(result.current.lobby).toBeNull();
  });

  it("refetches when gameId changes", async () => {
    const { rerender, result } = await renderLoaded(5);

    getLobbyMock.mockResolvedValueOnce(lobby(6));
    rerender({ id: 6 });

    await waitFor(() => expect(result.current.lobby).toEqual(lobby(6)));
    expect(getLobbyMock).toHaveBeenLastCalledWith(6);
  });

  it("activates a STOMP client and subscribes to the lobby topics on connect", async () => {
    await renderLoaded(5);
    const client = clients[0];

    expect(client.activate).toHaveBeenCalledTimes(1);
    expect(client.subscribe).not.toHaveBeenCalled();

    client.connect();

    expect(client.subscribe.mock.calls.map((c) => c[0])).toEqual([
      "/topic/lobby/5",
      "/topic/lobby/5/started",
      "/topic/public-games/removed",
    ]);
  });

  it("replaces the lobby with realtime updates", async () => {
    const { result } = await renderLoaded(5);
    clients[0].connect();

    clients[0].emit("/topic/lobby/5", lobby(5, ["host", "guest"]));

    expect(result.current.lobby).toEqual(lobby(5, ["host", "guest"]));
  });

  it("flags gameStarted when the started topic fires", async () => {
    const { result } = await renderLoaded(5);
    clients[0].connect();

    clients[0].emit("/topic/lobby/5/started", {});

    expect(result.current.gameStarted).toBe(true);
    expect(result.current.kicked).toBe(false);
  });

  it("flags kicked when this game is removed before it started", async () => {
    const { result } = await renderLoaded(5);
    clients[0].connect();

    clients[0].emit("/topic/public-games/removed", 5);

    expect(result.current.kicked).toBe(true);
  });

  it("ignores removal of a different game", async () => {
    const { result } = await renderLoaded(5);
    clients[0].connect();

    clients[0].emit("/topic/public-games/removed", 99);

    expect(result.current.kicked).toBe(false);
  });

  it("does not flag kicked when the game is removed after it started", async () => {
    const { result } = await renderLoaded(5);
    clients[0].connect();

    clients[0].emit("/topic/lobby/5/started", {});
    clients[0].emit("/topic/public-games/removed", 5);

    expect(result.current.gameStarted).toBe(true);
    expect(result.current.kicked).toBe(false);
  });

  it("deactivates the STOMP client on unmount", async () => {
    const { unmount } = await renderLoaded(5);

    unmount();

    expect(clients[0].deactivate).toHaveBeenCalledTimes(1);
  });

  describe("leave", () => {
    it("returns true and marks leaving on success", async () => {
      const { result } = await renderLoaded(5);
      leaveLobbyMock.mockResolvedValueOnce(undefined);

      let ok: boolean | undefined;
      await act(async () => {
        ok = await result.current.leave();
      });

      expect(ok).toBe(true);
      expect(leaveLobbyMock).toHaveBeenCalledWith(5);
      expect(result.current.leaving).toBe(true);
      expect(result.current.error).toBeNull();
    });

    it.each([
      ["a direct status", { status: 404 }],
      ["a response.status", { response: { status: 404 } }],
    ])("treats 404 via %s as already left (true, no error)", async (_label, err) => {
      const { result } = await renderLoaded(5);
      leaveLobbyMock.mockRejectedValueOnce(err);

      let ok: boolean | undefined;
      await act(async () => {
        ok = await result.current.leave();
      });

      expect(ok).toBe(true);
      expect(result.current.error).toBeNull();
    });

    it.each([
      ["a 500 status", { status: 500 }],
      ["a non-object error", "boom"],
      ["a null error", null],
      ["a non-numeric status", { status: "404" }],
      ["a non-object response", { response: "404" }],
    ])("returns false, sets an error and resets leaving on %s", async (_label, err) => {
      const { result } = await renderLoaded(5);
      leaveLobbyMock.mockRejectedValueOnce(err);

      let ok: boolean | undefined;
      await act(async () => {
        ok = await result.current.leave();
      });

      expect(ok).toBe(false);
      expect(result.current.error).toBe("Error al abandonar la partida.");
      expect(result.current.leaving).toBe(false);
    });
  });

  describe("start", () => {
    it("returns true on success without an error", async () => {
      const { result } = await renderLoaded(5);
      startGameMock.mockResolvedValueOnce(undefined);

      let ok: boolean | undefined;
      await act(async () => {
        ok = await result.current.start();
      });

      expect(ok).toBe(true);
      expect(startGameMock).toHaveBeenCalledWith(5);
      expect(result.current.error).toBeNull();
    });

    it.each([
      [{ status: 409 }, "La partida no se puede iniciar."],
      [{ response: { status: 403 } }, "Solo el anfitrión puede iniciar."],
      [{ status: 500 }, "Error al iniciar la partida."],
      [new Error("x"), "Error al iniciar la partida."],
    ])("returns false and maps %j to its error message", async (err, message) => {
      const { result } = await renderLoaded(5);
      startGameMock.mockRejectedValueOnce(err);

      let ok: boolean | undefined;
      await act(async () => {
        ok = await result.current.start();
      });

      expect(ok).toBe(false);
      expect(result.current.error).toBe(message);
    });
  });
});
