import { describe, expect, it, vi } from "vitest";
import { createGame, getPublicGames, joinGame, joinGameByCode } from "./games";
import { apiFetch } from "./api";

vi.mock("./api", () => ({ apiFetch: vi.fn() }));

const apiFetchMock = vi.mocked(apiFetch);

describe("games service", () => {
  it("createGame POSTs the configuration and returns the new id", async () => {
    apiFetchMock.mockResolvedValue({ id: 5 });
    const req = { maxJugadores: 4, numRondas: 3, esPrivada: false, scoringMethod: "CLASSIC" };

    await expect(createGame(req)).resolves.toEqual({ id: 5 });
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games", {
      method: "POST",
      body: JSON.stringify(req),
    });
  });

  it("getPublicGames GETs the public list", async () => {
    apiFetchMock.mockResolvedValue([]);

    await expect(getPublicGames()).resolves.toEqual([]);
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/public");
  });

  it("joinGame POSTs to the game join endpoint", async () => {
    apiFetchMock.mockResolvedValue(undefined);

    await expect(joinGame(5)).resolves.toBeUndefined();
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/5/join", { method: "POST" });
  });

  it("joinGameByCode POSTs the code and returns the game id", async () => {
    apiFetchMock.mockResolvedValue({ gameId: 5 });

    await expect(joinGameByCode("ABC123")).resolves.toEqual({ gameId: 5 });
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/join-by-code", {
      method: "POST",
      body: JSON.stringify({ codigo: "ABC123" }),
    });
  });

  it("propagates errors from apiFetch", async () => {
    const error = Object.assign(new Error("Game full"), { status: 409 });
    apiFetchMock.mockRejectedValue(error);

    await expect(joinGame(5)).rejects.toBe(error);
  });
});
