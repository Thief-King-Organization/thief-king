import { describe, expect, it, vi } from "vitest";
import { getPlayerStats, getProfile } from "./user";
import { apiFetch } from "./api";

vi.mock("./api", () => ({ apiFetch: vi.fn() }));

const apiFetchMock = vi.mocked(apiFetch);

describe("user service", () => {
  it("getPlayerStats GETs the stats", async () => {
    const stats = { gamesPlayed: 2, achievements: [] };
    apiFetchMock.mockResolvedValue(stats);

    await expect(getPlayerStats()).resolves.toBe(stats);
    expect(apiFetchMock).toHaveBeenCalledWith("/api/player/stats");
  });

  it("getProfile GETs the profile", async () => {
    const profile = { id: 1, alias: "ana" };
    apiFetchMock.mockResolvedValue(profile);

    await expect(getProfile()).resolves.toBe(profile);
    expect(apiFetchMock).toHaveBeenCalledWith("/api/player/profile");
  });

  it("propagates errors from apiFetch", async () => {
    const error = new Error("HTTP 500");
    apiFetchMock.mockRejectedValue(error);

    await expect(getPlayerStats()).rejects.toBe(error);
  });
});
