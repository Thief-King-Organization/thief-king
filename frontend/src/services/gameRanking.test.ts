import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { getAchievementIcon, loadRankingWithRetry } from "./gameRanking";
import { getFinalRanking, type FinalRankingDTO } from "./game";

vi.mock("./game", () => ({ getFinalRanking: vi.fn() }));

const getFinalRankingMock = vi.mocked(getFinalRanking);

function ranking(finalScores: FinalRankingDTO["finalScores"]): FinalRankingDTO {
  return { gameId: 7, finalScores, totalRounds: 3, achievements: [] };
}

const filled = ranking([
  {
    alias: "ana",
    bet: 1,
    wonTricks: 1,
    roundBasePoints: 20,
    trickBonusPoints: 10,
    roundTotalPoints: 30,
    accumulatedScore: 90,
    isWinner: true,
  },
]);
const empty = ranking([]);

function httpError(status: number) {
  return Object.assign(new Error(`HTTP ${status}`), { status });
}

describe("getAchievementIcon", () => {
  it.each([
    ["Maestro de bazas", "⚔"],
    ["Mayor botín", "💰"],
    ["Rey del desastre", "☠"],
    ["Otro logro", "✦"],
    ["", "✦"],
  ])("maps %j to %s", (title, icon) => {
    expect(getAchievementIcon(title)).toBe(icon);
  });
});

describe("loadRankingWithRetry", () => {
  beforeEach(() => {
    vi.useFakeTimers();
    getFinalRankingMock.mockReset();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("returns the ranking at once when the first response has scores", async () => {
    getFinalRankingMock.mockResolvedValue(filled);

    await expect(loadRankingWithRetry(7)).resolves.toBe(filled);
    expect(getFinalRankingMock).toHaveBeenCalledTimes(1);
    expect(getFinalRankingMock).toHaveBeenCalledWith(7);
  });

  it("waits 500 ms between attempts while the ranking is empty", async () => {
    getFinalRankingMock.mockResolvedValueOnce(empty).mockResolvedValueOnce(filled);

    const result = loadRankingWithRetry(7);
    await vi.advanceTimersByTimeAsync(499);
    expect(getFinalRankingMock).toHaveBeenCalledTimes(1);

    await vi.advanceTimersByTimeAsync(1);
    await expect(result).resolves.toBe(filled);
    expect(getFinalRankingMock).toHaveBeenCalledTimes(2);
  });

  it("treats a missing finalScores array as an empty ranking", async () => {
    getFinalRankingMock
      .mockResolvedValueOnce({ ...empty, finalScores: undefined } as unknown as FinalRankingDTO)
      .mockResolvedValueOnce(filled);

    const result = loadRankingWithRetry(7);
    await vi.advanceTimersByTimeAsync(500);
    await expect(result).resolves.toBe(filled);
  });

  it("makes up to 8 attempts on an empty ranking and returns the last empty response", async () => {
    getFinalRankingMock.mockResolvedValue(empty);

    const result = loadRankingWithRetry(7);
    await vi.advanceTimersByTimeAsync(500 * 7);

    await expect(result).resolves.toBe(empty);
    expect(getFinalRankingMock).toHaveBeenCalledTimes(8);
  });

  it("finds a ranking that only appears on the 8th attempt", async () => {
    for (let i = 0; i < 7; i++) getFinalRankingMock.mockResolvedValueOnce(empty);
    getFinalRankingMock.mockResolvedValueOnce(filled);

    const result = loadRankingWithRetry(7);
    await vi.advanceTimersByTimeAsync(500 * 7);

    await expect(result).resolves.toBe(filled);
    expect(getFinalRankingMock).toHaveBeenCalledTimes(8);
  });

  it("retries after a transient error and returns the later ranking", async () => {
    getFinalRankingMock.mockRejectedValueOnce(httpError(500)).mockResolvedValueOnce(filled);

    const result = loadRankingWithRetry(7);
    await vi.advanceTimersByTimeAsync(500);

    await expect(result).resolves.toBe(filled);
    expect(getFinalRankingMock).toHaveBeenCalledTimes(2);
  });

  it("throws the last error when all 8 attempts fail", async () => {
    const last = httpError(503);
    for (let i = 0; i < 7; i++) getFinalRankingMock.mockRejectedValueOnce(httpError(500));
    getFinalRankingMock.mockRejectedValueOnce(last);

    const result = loadRankingWithRetry(7);
    const assertion = expect(result).rejects.toBe(last);
    await vi.advanceTimersByTimeAsync(500 * 7);

    await assertion;
    expect(getFinalRankingMock).toHaveBeenCalledTimes(8);
  });

  it("prefers the last empty response over an earlier error when attempts run out", async () => {
    getFinalRankingMock.mockRejectedValueOnce(httpError(500)).mockResolvedValue(empty);

    const result = loadRankingWithRetry(7);
    await vi.advanceTimersByTimeAsync(500 * 7);

    await expect(result).resolves.toBe(empty);
    expect(getFinalRankingMock).toHaveBeenCalledTimes(8);
  });

  it("returns the last empty response when only the final attempt fails", async () => {
    const last = httpError(500);
    for (let i = 0; i < 7; i++) getFinalRankingMock.mockResolvedValueOnce(empty);
    getFinalRankingMock.mockRejectedValueOnce(last);

    const result = loadRankingWithRetry(7);
    await vi.advanceTimersByTimeAsync(500 * 7);

    await expect(result).resolves.toBe(empty);
    expect(getFinalRankingMock).toHaveBeenCalledTimes(8);
  });

  it.each([401, 403])("rethrows a %i error immediately without retrying", async (status) => {
    const error = httpError(status);
    getFinalRankingMock.mockRejectedValue(error);

    await expect(loadRankingWithRetry(7)).rejects.toBe(error);
    expect(getFinalRankingMock).toHaveBeenCalledTimes(1);
    expect(vi.getTimerCount()).toBe(0);
  });

  it.each([401, 403])("rethrows a %i error that happens after an empty response", async (status) => {
    const error = httpError(status);
    getFinalRankingMock.mockResolvedValueOnce(empty).mockRejectedValueOnce(error);

    const result = loadRankingWithRetry(7);
    const assertion = expect(result).rejects.toBe(error);
    await vi.advanceTimersByTimeAsync(500);

    await assertion;
    expect(getFinalRankingMock).toHaveBeenCalledTimes(2);
  });
});
