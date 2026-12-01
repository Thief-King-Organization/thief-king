import { describe, expect, it, vi } from "vitest";
import {
  acknowledgeRoundSummary,
  getFinalRanking,
  getMyHand,
  getTableState,
  leaveGame,
  makeBet,
  playCard,
} from "./game";
import { apiFetch } from "./api";

vi.mock("./api", () => ({ apiFetch: vi.fn() }));

const apiFetchMock = vi.mocked(apiFetch);

describe("game service", () => {
  it("getMyHand GETs the hand of the game", async () => {
    const hand = { gameId: 3, ronda: 1, cartas: [] };
    apiFetchMock.mockResolvedValue(hand);

    await expect(getMyHand(3)).resolves.toBe(hand);
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/3/hand");
  });

  it("getTableState GETs the table state of the game", async () => {
    const state = { gameId: 3 };
    apiFetchMock.mockResolvedValue(state);

    await expect(getTableState(3)).resolves.toBe(state);
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/3/table-state");
  });

  it("makeBet POSTs the bet", async () => {
    apiFetchMock.mockResolvedValue(undefined);

    await expect(makeBet(3, { bet: 2 })).resolves.toBeUndefined();
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/3/bet", {
      method: "POST",
      body: JSON.stringify({ bet: 2 }),
    });
  });

  it("playCard POSTs the card and the gata-ladrona mode", async () => {
    apiFetchMock.mockResolvedValue(undefined);

    await expect(playCard(3, { cardId: 9, gataLadronaMode: "HUIDA" })).resolves.toBeUndefined();
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/3/play-card", {
      method: "POST",
      body: JSON.stringify({ cardId: 9, gataLadronaMode: "HUIDA" }),
    });
  });

  it("playCard omits the mode when it is not given", async () => {
    apiFetchMock.mockResolvedValue(undefined);

    await playCard(3, { cardId: 9 });
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/3/play-card", {
      method: "POST",
      body: JSON.stringify({ cardId: 9 }),
    });
  });

  it("acknowledgeRoundSummary POSTs without a body", async () => {
    apiFetchMock.mockResolvedValue(undefined);

    await expect(acknowledgeRoundSummary(3)).resolves.toBeUndefined();
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/3/round-summary/ack", { method: "POST" });
  });

  it("getFinalRanking GETs the ranking", async () => {
    const ranking = { gameId: 3, finalScores: [], totalRounds: 2, achievements: [] };
    apiFetchMock.mockResolvedValue(ranking);

    await expect(getFinalRanking(3)).resolves.toBe(ranking);
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/3/ranking");
  });

  it("leaveGame POSTs and skips the auth logout on 401/403", async () => {
    apiFetchMock.mockResolvedValue(undefined);

    await expect(leaveGame(3)).resolves.toBeUndefined();
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/3/leave_game", {
      method: "POST",
      skipAuthLogout: true,
    });
  });

  it("propagates errors from apiFetch", async () => {
    const error = Object.assign(new Error("Not your turn"), { status: 409 });
    apiFetchMock.mockRejectedValue(error);

    await expect(makeBet(3, { bet: 1 })).rejects.toBe(error);
  });
});
