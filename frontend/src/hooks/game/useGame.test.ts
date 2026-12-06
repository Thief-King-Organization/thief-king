import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { useGame } from "./useGame";
import { createStompClient } from "../../realtime/stompClient";
import {
  acknowledgeRoundSummary,
  getTableState,
  leaveGame,
  makeBet,
  playCard,
  type TableStateDTO,
} from "../../services/game";

vi.mock("../../realtime/stompClient", () => ({ createStompClient: vi.fn() }));
vi.mock("../../services/game", () => ({
  getTableState: vi.fn(),
  makeBet: vi.fn(),
  playCard: vi.fn(),
  acknowledgeRoundSummary: vi.fn(),
  leaveGame: vi.fn(),
}));

type Handler = (msg: { body: string }) => Promise<void> | void;

type FakeClient = {
  onConnect: (() => void) | null;
  subscribe: ReturnType<typeof vi.fn>;
  activate: ReturnType<typeof vi.fn>;
  deactivate: ReturnType<typeof vi.fn>;
  handlers: Map<string, Handler>;
};

const GAME_ID = 7;
let client: FakeClient;

function makeFakeClient(): FakeClient {
  const handlers = new Map<string, Handler>();
  return {
    onConnect: null,
    handlers,
    subscribe: vi.fn((destination: string, handler: Handler) => {
      handlers.set(destination, handler);
      return { unsubscribe: vi.fn() };
    }),
    activate: vi.fn(),
    deactivate: vi.fn(),
  };
}

function makeState(ronda: number): TableStateDTO {
  return {
    gameId: GAME_ID,
    ronda,
    numRondas: 10,
    faseRonda: null,
    bazaActual: null,
    turnoJugadorIndex: null,
    liderJugadorIndex: null,
    jugadores: [],
    miMano: [],
    winningCard: null,
    winningPlayerAlias: null,
    winningPlayerIndex: null,
    lastPlayedCard: null,
    lastPlayedPlayerAlias: null,
    lastPlayedPlayerIndex: null,
  };
}

function deferred<T>() {
  let resolve!: (value: T) => void;
  let reject!: (reason: unknown) => void;
  const promise = new Promise<T>((res, rej) => {
    resolve = res;
    reject = rej;
  });
  return { promise, resolve, reject };
}

async function flush() {
  await act(async () => {});
}

async function emit(topic: string, body: unknown) {
  const handler = client.handlers.get(topic);
  if (!handler) {
    throw new Error(`No subscription for ${topic}`);
  }
  await act(async () => {
    await handler({ body: JSON.stringify(body) });
  });
}

async function emitRound(fase: string) {
  await emit(`/topic/game/${GAME_ID}/round`, { gameId: GAME_ID, ronda: 1, fase });
}

async function advance(ms: number) {
  await act(async () => {
    vi.advanceTimersByTime(ms);
  });
}

async function renderConnected() {
  const view = renderHook(() => useGame(GAME_ID));
  await flush();
  act(() => {
    client.onConnect?.();
  });
  return view;
}

describe("useGame", () => {
  beforeEach(() => {
    vi.resetAllMocks();
    vi.useFakeTimers();
    client = makeFakeClient();
    vi.mocked(createStompClient).mockImplementation(
      () => client as unknown as ReturnType<typeof createStompClient>
    );
    vi.mocked(getTableState).mockResolvedValue(makeState(1));
    vi.mocked(acknowledgeRoundSummary).mockResolvedValue(undefined);
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  describe("initial state", () => {
    it("starts loading, then exposes the table state of the game", async () => {
      const state = makeState(3);
      vi.mocked(getTableState).mockResolvedValue(state);

      const { result } = renderHook(() => useGame(GAME_ID));

      expect(result.current.loading).toBe(true);
      expect(result.current.tableState).toBeNull();
      expect(result.current.uiPhase).toBe("IDLE");
      expect(result.current.gameFinished).toBe(false);
      expect(result.current.roundScores).toBeNull();
      expect(result.current.betEvent).toBeNull();
      expect(result.current.playerLeftEvent).toBeNull();
      expect(result.current.stompClient).toBeNull();
      expect(result.current.scoreSummaryDuration).toBe(30000);

      await flush();

      expect(getTableState).toHaveBeenCalledWith(GAME_ID);
      expect(result.current.loading).toBe(false);
      expect(result.current.tableState).toBe(state);
    });

    it("stops loading and keeps a null table state when loading fails", async () => {
      const warn = vi.spyOn(console, "warn").mockImplementation(() => {});
      const error = new Error("boom");
      vi.mocked(getTableState).mockRejectedValue(error);

      const { result } = renderHook(() => useGame(GAME_ID));
      await flush();

      expect(result.current.loading).toBe(false);
      expect(result.current.tableState).toBeNull();
      expect(warn).toHaveBeenCalledWith("No se pudo obtener el estado de la mesa", error);
    });
  });

  describe("realtime connection", () => {
    it("activates the client and subscribes to every game topic on connect", async () => {
      await renderConnected();

      expect(client.activate).toHaveBeenCalledTimes(1);
      expect(client.subscribe.mock.calls.map(([dest]) => dest)).toEqual([
        `/topic/game/${GAME_ID}/round`,
        `/topic/game/${GAME_ID}/score`,
        `/topic/game/${GAME_ID}/bets`,
        `/topic/table/${GAME_ID}`,
        `/topic/game/${GAME_ID}/player-left`,
      ]);
    });

    it("exposes the client once a round message arrives and deactivates it on unmount", async () => {
      const { result, unmount } = await renderConnected();
      expect(result.current.stompClient).toBeNull();

      await emitRound("SHUFFLING");
      expect(result.current.stompClient).toBe(client);

      unmount();
      expect(client.deactivate).toHaveBeenCalledTimes(1);
    });
  });

  describe("stale table state responses", () => {
    it("ignores an older getTableState response that resolves after a newer one", async () => {
      const { result } = await renderConnected();

      const older = deferred<TableStateDTO>();
      const newer = deferred<TableStateDTO>();
      vi.mocked(getTableState)
        .mockReturnValueOnce(older.promise)
        .mockReturnValueOnce(newer.promise);

      let olderCall!: Promise<void>;
      let newerCall!: Promise<void>;
      act(() => {
        olderCall = result.current.reload();
        newerCall = result.current.reload();
      });

      const newerState = makeState(5);
      await act(async () => {
        newer.resolve(newerState);
        await newerCall;
      });
      expect(result.current.tableState).toBe(newerState);

      await act(async () => {
        older.resolve(makeState(4));
        await olderCall;
      });
      expect(result.current.tableState).toBe(newerState);
    });

    it("applies responses that resolve in request order", async () => {
      const { result } = await renderConnected();
      const first = makeState(4);
      const second = makeState(5);
      vi.mocked(getTableState).mockResolvedValueOnce(first).mockResolvedValueOnce(second);

      await act(async () => {
        await result.current.reload();
      });
      expect(result.current.tableState).toBe(first);

      await act(async () => {
        await result.current.reload();
      });
      expect(result.current.tableState).toBe(second);
    });
  });

  describe("round events", () => {
    it("SHUFFLING shows the shuffle phase without reloading", async () => {
      const { result } = await renderConnected();
      vi.mocked(getTableState).mockClear();

      await emitRound("SHUFFLING");

      expect(result.current.uiPhase).toBe("SHUFFLING");
      expect(getTableState).not.toHaveBeenCalled();
    });

    it("DEALT reloads, shows the hand preview and moves to BETTING after 2500ms", async () => {
      const { result } = await renderConnected();
      const dealt = makeState(2);
      vi.mocked(getTableState).mockResolvedValue(dealt);

      await emitRound("DEALT");

      expect(result.current.tableState).toBe(dealt);
      expect(result.current.uiPhase).toBe("HAND_PREVIEW");

      await advance(2499);
      expect(result.current.uiPhase).toBe("HAND_PREVIEW");

      await advance(1);
      expect(result.current.uiPhase).toBe("BETTING");
    });

    it("BETS after SHUFFLING shows the hand preview first, then BETTING", async () => {
      const { result } = await renderConnected();
      await emitRound("SHUFFLING");

      await emitRound("BETS");
      expect(result.current.uiPhase).toBe("HAND_PREVIEW");

      await advance(2500);
      expect(result.current.uiPhase).toBe("BETTING");
    });

    it("BETS outside the preview goes straight to BETTING", async () => {
      const { result } = await renderConnected();
      vi.mocked(getTableState).mockClear();

      await emitRound("BETS");

      expect(getTableState).toHaveBeenCalledTimes(1);
      expect(result.current.uiPhase).toBe("BETTING");
    });

    it("the BETS preview timeout only moves HAND_PREVIEW to BETTING", async () => {
      const { result } = await renderConnected();
      await emitRound("SHUFFLING");
      await emitRound("BETS");
      expect(result.current.uiPhase).toBe("HAND_PREVIEW");

      await act(async () => {
        await result.current.dismissScoreSummary();
      });
      expect(result.current.uiPhase).toBe("IDLE");

      await advance(2500);
      expect(result.current.uiPhase).toBe("IDLE");
    });

    it.each(["GAMEPLAY", "JUEGO"])("%s reloads and switches to GAMEPLAY", async (fase) => {
      const { result } = await renderConnected();
      const playing = makeState(3);
      vi.mocked(getTableState).mockResolvedValue(playing);

      await emitRound(fase);

      expect(result.current.tableState).toBe(playing);
      expect(result.current.uiPhase).toBe("GAMEPLAY");
    });

    it("SCORE_SUMMARY round event changes nothing and does not reload", async () => {
      const { result } = await renderConnected();
      await emitRound("SHUFFLING");
      vi.mocked(getTableState).mockClear();

      await emitRound("SCORE_SUMMARY");

      expect(result.current.uiPhase).toBe("SHUFFLING");
      expect(getTableState).not.toHaveBeenCalled();
    });

    it("GAME_FINISHED marks the game finished, resets the phase and clears scores", async () => {
      const { result } = await renderConnected();
      await emitRound("GAMEPLAY");

      await emitRound("GAME_FINISHED");

      expect(result.current.gameFinished).toBe(true);
      expect(result.current.uiPhase).toBe("IDLE");
      expect(result.current.roundScores).toBeNull();
    });

    it("an unknown phase only reloads the table state", async () => {
      const { result } = await renderConnected();
      await emitRound("SHUFFLING");
      vi.mocked(getTableState).mockClear();

      await emitRound("OTHER");

      expect(getTableState).toHaveBeenCalledTimes(1);
      expect(result.current.uiPhase).toBe("SHUFFLING");
    });

    it("a new round event cancels the pending preview timeout", async () => {
      const { result } = await renderConnected();
      await emitRound("DEALT");

      await emitRound("GAME_FINISHED");
      await advance(2500);

      expect(result.current.uiPhase).toBe("IDLE");
    });
  });

  describe("score summary", () => {
    const scores = [
      { alias: "ana", bet: 1, wonTricks: 1, roundBasePoints: 20, trickBonusPoints: 10 },
    ];

    it("shows the scores 2500ms after they arrive and auto-dismisses after 30s", async () => {
      const { result } = await renderConnected();

      await emit(`/topic/game/${GAME_ID}/score`, scores);
      expect(result.current.roundScores).toBeNull();

      await advance(2500);
      expect(result.current.roundScores).toEqual(scores);
      expect(result.current.uiPhase).toBe("SCORE_SUMMARY");

      await advance(29999);
      expect(acknowledgeRoundSummary).not.toHaveBeenCalled();

      await advance(1);
      expect(result.current.roundScores).toBeNull();
      expect(result.current.uiPhase).toBe("IDLE");
      expect(acknowledgeRoundSummary).toHaveBeenCalledTimes(1);
      expect(acknowledgeRoundSummary).toHaveBeenCalledWith(GAME_ID);
    });

    it("manual dismiss acknowledges once and cancels the auto-dismiss", async () => {
      const { result } = await renderConnected();
      await emit(`/topic/game/${GAME_ID}/score`, scores);
      await advance(2500);

      await act(async () => {
        await result.current.dismissScoreSummary();
        await result.current.dismissScoreSummary();
      });
      await advance(30000);

      expect(result.current.roundScores).toBeNull();
      expect(result.current.uiPhase).toBe("IDLE");
      expect(acknowledgeRoundSummary).toHaveBeenCalledTimes(1);
    });

    it("swallows a failing acknowledgement", async () => {
      vi.mocked(acknowledgeRoundSummary).mockRejectedValue(new Error("already advanced"));
      const { result } = await renderConnected();

      await act(async () => {
        await expect(result.current.dismissScoreSummary()).resolves.toBeUndefined();
      });
      expect(result.current.uiPhase).toBe("IDLE");
    });

    it("a round event before the delay cancels the pending score summary", async () => {
      const { result } = await renderConnected();
      await emit(`/topic/game/${GAME_ID}/score`, scores);

      await emitRound("SHUFFLING");
      await advance(2500);

      expect(result.current.roundScores).toBeNull();
      expect(result.current.uiPhase).toBe("SHUFFLING");
    });
  });

  describe("other topics", () => {
    it("bets topic exposes the bet event and reloads", async () => {
      const { result } = await renderConnected();
      const updated = makeState(2);
      vi.mocked(getTableState).mockResolvedValue(updated);
      const event = { gameId: GAME_ID, roundNumber: 2, phase: "BETS", currentTurn: 1, bets: { 0: 1 } };

      await emit(`/topic/game/${GAME_ID}/bets`, event);

      expect(result.current.betEvent).toEqual(event);
      expect(result.current.tableState).toBe(updated);
    });

    it("table topic reloads the table state", async () => {
      const { result } = await renderConnected();
      const updated = makeState(6);
      vi.mocked(getTableState).mockResolvedValue(updated);

      await emit(`/topic/table/${GAME_ID}`, {});

      expect(result.current.tableState).toBe(updated);
    });

    it("player-left topic exposes the event and reloads", async () => {
      const { result } = await renderConnected();
      const updated = makeState(6);
      vi.mocked(getTableState).mockResolvedValue(updated);
      const event = { gameId: GAME_ID, alias: "bob" };

      await emit(`/topic/game/${GAME_ID}/player-left`, event);

      expect(result.current.playerLeftEvent).toEqual(event);
      expect(result.current.tableState).toBe(updated);
    });
  });

  describe("actions", () => {
    it("makeBetAction sends the bet and flags submission while in flight", async () => {
      const { result } = await renderConnected();
      const pending = deferred<void>();
      vi.mocked(makeBet).mockReturnValue(pending.promise);

      let call!: Promise<void>;
      act(() => {
        call = result.current.makeBetAction(2);
      });
      expect(result.current.submittingBet).toBe(true);
      expect(makeBet).toHaveBeenCalledWith(GAME_ID, { bet: 2 });

      await act(async () => {
        pending.resolve();
        await call;
      });
      expect(result.current.submittingBet).toBe(false);
    });

    it("makeBetAction rethrows the error and resets the submission flag", async () => {
      const { result } = await renderConnected();
      vi.mocked(makeBet).mockRejectedValue(new Error("invalid"));

      await act(async () => {
        await expect(result.current.makeBetAction(9)).rejects.toThrow("invalid");
      });
      expect(result.current.submittingBet).toBe(false);
    });

    it("playCardAction sends the card and mode and flags submission while in flight", async () => {
      const { result } = await renderConnected();
      const pending = deferred<void>();
      vi.mocked(playCard).mockReturnValue(pending.promise);

      let call!: Promise<void>;
      act(() => {
        call = result.current.playCardAction(11, "HUIDA");
      });
      expect(result.current.submittingPlayCard).toBe(true);
      expect(playCard).toHaveBeenCalledWith(GAME_ID, { cardId: 11, gataLadronaMode: "HUIDA" });

      await act(async () => {
        pending.resolve();
        await call;
      });
      expect(result.current.submittingPlayCard).toBe(false);
    });

    it("playCardAction rethrows the error and resets the submission flag", async () => {
      const { result } = await renderConnected();
      vi.mocked(playCard).mockRejectedValue(new Error("not your turn"));

      await act(async () => {
        await expect(result.current.playCardAction(11)).rejects.toThrow("not your turn");
      });
      expect(playCard).toHaveBeenCalledWith(GAME_ID, { cardId: 11, gataLadronaMode: undefined });
      expect(result.current.submittingPlayCard).toBe(false);
    });

    it("leaveGame leaves this game", async () => {
      const { result } = await renderConnected();
      vi.mocked(leaveGame).mockResolvedValue(undefined);

      await act(async () => {
        await result.current.leaveGame();
      });

      expect(leaveGame).toHaveBeenCalledWith(GAME_ID);
    });
  });
});
