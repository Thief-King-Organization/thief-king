import { act, renderHook, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { usePlayerStats } from "./usePlayersStats";
import { getPlayerStats, type PlayerStatsDTO } from "../services/user";

vi.mock("../services/user", () => ({ getPlayerStats: vi.fn() }));

const getPlayerStatsMock = vi.mocked(getPlayerStats);

function stats(gamesPlayed: number): PlayerStatsDTO {
  return {
    gamesPlayed,
    gamesWon: 1,
    winRate: 0.5,
    bestScore: 20,
    averageScore: 10,
    podiumsTotal: 2,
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

describe("usePlayerStats", () => {
  beforeEach(() => {
    getPlayerStatsMock.mockReset();
  });

  it("fetches on mount, goes loading -> ready and exposes the stats", async () => {
    const d = deferred<PlayerStatsDTO>();
    getPlayerStatsMock.mockReturnValueOnce(d.promise);

    const { result } = renderHook(() => usePlayerStats());

    expect(result.current.status).toBe("loading");
    expect(result.current.stats).toBeNull();
    expect(result.current.error).toBeNull();
    expect(getPlayerStatsMock).toHaveBeenCalledTimes(1);

    await act(async () => d.resolve(stats(4)));

    expect(result.current.status).toBe("ready");
    expect(result.current.stats).toEqual(stats(4));
    expect(result.current.error).toBeNull();
  });

  it("exposes the Error message on failure", async () => {
    getPlayerStatsMock.mockRejectedValueOnce(new Error("No autorizado"));

    const { result } = renderHook(() => usePlayerStats());

    await waitFor(() => expect(result.current.status).toBe("error"));
    expect(result.current.error).toBe("No autorizado");
    expect(result.current.stats).toBeNull();
  });

  it("falls back to a generic message for non-Error rejections", async () => {
    getPlayerStatsMock.mockRejectedValueOnce({ status: 500 });

    const { result } = renderHook(() => usePlayerStats());

    await waitFor(() => expect(result.current.status).toBe("error"));
    expect(result.current.error).toBe("Error al cargar estadísticas.");
  });

  it("refetch reloads, clearing a previous error", async () => {
    getPlayerStatsMock.mockRejectedValueOnce(new Error("fail"));
    const { result } = renderHook(() => usePlayerStats());
    await waitFor(() => expect(result.current.status).toBe("error"));

    const d = deferred<PlayerStatsDTO>();
    getPlayerStatsMock.mockReturnValueOnce(d.promise);
    act(() => void result.current.refetch());

    expect(result.current.status).toBe("loading");
    expect(result.current.error).toBeNull();

    await act(async () => d.resolve(stats(9)));
    expect(result.current.status).toBe("ready");
    expect(result.current.stats).toEqual(stats(9));
    expect(getPlayerStatsMock).toHaveBeenCalledTimes(2);
  });

  it("ignores stale responses and rejections resolving after a newer request", async () => {
    const first = deferred<PlayerStatsDTO>();
    const second = deferred<PlayerStatsDTO>();
    const third = deferred<PlayerStatsDTO>();
    getPlayerStatsMock
      .mockReturnValueOnce(first.promise)
      .mockReturnValueOnce(second.promise)
      .mockReturnValueOnce(third.promise);

    const { result } = renderHook(() => usePlayerStats());
    act(() => void result.current.refetch());
    act(() => void result.current.refetch());

    await act(async () => third.resolve(stats(3)));
    await act(async () => first.resolve(stats(1)));
    await act(async () => second.reject(new Error("old")));

    expect(result.current.stats).toEqual(stats(3));
    expect(result.current.status).toBe("ready");
    expect(result.current.error).toBeNull();
  });
});
