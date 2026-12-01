import { describe, expect, it, vi } from "vitest";
import { getActiveLobby, getLobby, leaveLobby, startGame } from "./lobby";
import { apiFetch } from "./api";

vi.mock("./api", () => ({ apiFetch: vi.fn() }));

const apiFetchMock = vi.mocked(apiFetch);

describe("lobby service", () => {
  it("getLobby GETs the lobby of the game", async () => {
    const lobby = { id: 4, jugadores: [] };
    apiFetchMock.mockResolvedValue(lobby);

    await expect(getLobby(4)).resolves.toBe(lobby);
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/4/lobby");
  });

  it("leaveLobby POSTs and skips the auth logout", async () => {
    apiFetchMock.mockResolvedValue(undefined);

    await expect(leaveLobby(4)).resolves.toBeUndefined();
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/4/leave_lobby", {
      method: "POST",
      skipAuthLogout: true,
    });
  });

  it("getActiveLobby GETs the active game and skips the auth logout", async () => {
    apiFetchMock.mockResolvedValue({ id: 4 });

    await expect(getActiveLobby()).resolves.toEqual({ id: 4 });
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/active", { skipAuthLogout: true });
  });

  it("startGame POSTs to the start endpoint", async () => {
    apiFetchMock.mockResolvedValue(undefined);

    await expect(startGame(4)).resolves.toBeUndefined();
    expect(apiFetchMock).toHaveBeenCalledWith("/api/games/4/start", { method: "POST" });
  });

  it("propagates errors from apiFetch", async () => {
    const error = Object.assign(new Error("Not host"), { status: 403 });
    apiFetchMock.mockRejectedValue(error);

    await expect(startGame(4)).rejects.toBe(error);
  });
});
