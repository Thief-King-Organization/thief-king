import { act, renderHook, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { useHistory } from "./useHistory";
import { getGameHistory, type GameHistoryDTO } from "../services/history";

vi.mock("../services/history", () => ({ getGameHistory: vi.fn() }));

const getGameHistoryMock = vi.mocked(getGameHistory);

function game(gameId: number): GameHistoryDTO {
  return {
    gameId,
    endDate: "2026-01-01T00:00:00Z",
    scoringMethod: "CLASSIC",
    numRounds: 3,
    myRanking: 1,
    myScore: 10,
    participants: [],
    achievements: [],
  };
}

function deferred<T>() {
  let resolve!: (v: T) => void;
  let reject!: (e: unknown) => void;
  const promise = new Promise<T>((res, rej) => {
    resolve = res;
    reject = rej;
  });
  return { promise, resolve, reject };
}

describe("useHistory", () => {
  beforeEach(() => {
    getGameHistoryMock.mockReset();
  });

  it("fetches on mount with empty filters, goes loading -> ready and exposes games", async () => {
    const d = deferred<GameHistoryDTO[]>();
    getGameHistoryMock.mockReturnValueOnce(d.promise);

    const { result } = renderHook(() => useHistory());

    expect(result.current.status).toBe("loading");
    expect(result.current.games).toEqual([]);
    expect(result.current.error).toBeNull();
    expect(result.current.filters).toEqual({});
    expect(getGameHistoryMock).toHaveBeenCalledTimes(1);
    expect(getGameHistoryMock).toHaveBeenCalledWith({});

    await act(async () => d.resolve([game(1), game(2)]));

    expect(result.current.status).toBe("ready");
    expect(result.current.games).toEqual([game(1), game(2)]);
    expect(result.current.error).toBeNull();
  });

  it("exposes the Error message and status error when the fetch fails", async () => {
    getGameHistoryMock.mockRejectedValueOnce(new Error("Servidor caído"));

    const { result } = renderHook(() => useHistory());

    await waitFor(() => expect(result.current.status).toBe("error"));
    expect(result.current.error).toBe("Servidor caído");
    expect(result.current.games).toEqual([]);
  });

  it("falls back to a generic message for non-Error rejections", async () => {
    getGameHistoryMock.mockRejectedValueOnce("boom");

    const { result } = renderHook(() => useHistory());

    await waitFor(() => expect(result.current.status).toBe("error"));
    expect(result.current.error).toBe("Error al cargar el historial.");
  });

  it("refetches with the new filter when each setter is used, mapping empty strings to undefined", async () => {
    getGameHistoryMock.mockResolvedValue([]);
    const { result } = renderHook(() => useHistory());
    await waitFor(() => expect(result.current.status).toBe("ready"));

    act(() => result.current.setFromDate("2026-01-01"));
    await waitFor(() => expect(result.current.status).toBe("ready"));
    expect(result.current.filters).toEqual({ from: "2026-01-01" });
    expect(getGameHistoryMock).toHaveBeenLastCalledWith({ from: "2026-01-01" });

    act(() => result.current.setToDate("2026-02-01"));
    await waitFor(() => expect(result.current.status).toBe("ready"));
    expect(getGameHistoryMock).toHaveBeenLastCalledWith({ from: "2026-01-01", to: "2026-02-01" });

    act(() => result.current.setPlayerAlias("rogue"));
    await waitFor(() => expect(result.current.status).toBe("ready"));
    expect(getGameHistoryMock).toHaveBeenLastCalledWith({
      from: "2026-01-01",
      to: "2026-02-01",
      playerAlias: "rogue",
    });

    act(() => {
      result.current.setFromDate("");
      result.current.setToDate("");
      result.current.setPlayerAlias("");
    });
    await waitFor(() => expect(result.current.status).toBe("ready"));
    expect(result.current.filters).toEqual({ from: undefined, to: undefined, playerAlias: undefined });
    expect(getGameHistoryMock).toHaveBeenLastCalledWith({
      from: undefined,
      to: undefined,
      playerAlias: undefined,
    });
  });

  it("setFilters replaces the filters and triggers a fetch", async () => {
    getGameHistoryMock.mockResolvedValue([]);
    const { result } = renderHook(() => useHistory());
    await waitFor(() => expect(result.current.status).toBe("ready"));

    act(() => result.current.setFilters({ playerAlias: "x" }));
    await waitFor(() => expect(getGameHistoryMock).toHaveBeenCalledTimes(2));
    expect(getGameHistoryMock).toHaveBeenLastCalledWith({ playerAlias: "x" });
  });

  it("refetch re-requests with the current filters and clears a previous error", async () => {
    getGameHistoryMock.mockRejectedValueOnce(new Error("fail"));
    const { result } = renderHook(() => useHistory());
    await waitFor(() => expect(result.current.status).toBe("error"));

    const d = deferred<GameHistoryDTO[]>();
    getGameHistoryMock.mockReturnValueOnce(d.promise);
    act(() => result.current.refetch());

    expect(result.current.status).toBe("loading");
    expect(result.current.error).toBeNull();
    expect(getGameHistoryMock).toHaveBeenCalledTimes(2);
    expect(getGameHistoryMock).toHaveBeenLastCalledWith({});

    await act(async () => d.resolve([game(7)]));
    expect(result.current.status).toBe("ready");
    expect(result.current.games).toEqual([game(7)]);
  });

  it("ignores a stale response that resolves after a newer one", async () => {
    const first = deferred<GameHistoryDTO[]>();
    const second = deferred<GameHistoryDTO[]>();
    getGameHistoryMock.mockReturnValueOnce(first.promise).mockReturnValueOnce(second.promise);

    const { result } = renderHook(() => useHistory());
    act(() => result.current.refetch());

    await act(async () => second.resolve([game(2)]));
    expect(result.current.games).toEqual([game(2)]);

    await act(async () => first.resolve([game(1)]));
    expect(result.current.games).toEqual([game(2)]);
    expect(result.current.status).toBe("ready");
  });

  it("ignores a stale rejection that arrives after a newer success", async () => {
    const first = deferred<GameHistoryDTO[]>();
    const second = deferred<GameHistoryDTO[]>();
    getGameHistoryMock.mockReturnValueOnce(first.promise).mockReturnValueOnce(second.promise);

    const { result } = renderHook(() => useHistory());
    act(() => result.current.refetch());

    await act(async () => second.resolve([game(2)]));
    await act(async () => first.reject(new Error("old")));

    expect(result.current.status).toBe("ready");
    expect(result.current.error).toBeNull();
    expect(result.current.games).toEqual([game(2)]);
  });
});
