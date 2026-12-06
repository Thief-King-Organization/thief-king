import { describe, expect, it, vi } from "vitest";
import { getGameHistory } from "./history";
import { apiFetch } from "./api";

vi.mock("./api", () => ({ apiFetch: vi.fn() }));

const apiFetchMock = vi.mocked(apiFetch);

describe("getGameHistory", () => {
  it("GETs the history without a query string when there are no filters", async () => {
    apiFetchMock.mockResolvedValue([]);

    await expect(getGameHistory()).resolves.toEqual([]);
    expect(apiFetchMock).toHaveBeenCalledWith("/api/player/games/history");
  });

  it("omits empty filter values", async () => {
    apiFetchMock.mockResolvedValue([]);

    await getGameHistory({ from: "", to: "", playerAlias: "" });
    expect(apiFetchMock).toHaveBeenCalledWith("/api/player/games/history");
  });

  it("adds every filter in from, to, playerAlias order", async () => {
    apiFetchMock.mockResolvedValue([]);

    await getGameHistory({ playerAlias: "ana", to: "2026-02-01", from: "2026-01-01" });
    expect(apiFetchMock).toHaveBeenCalledWith(
      "/api/player/games/history?from=2026-01-01&to=2026-02-01&playerAlias=ana",
    );
  });

  it("adds only the filters that are set and URL-encodes them", async () => {
    apiFetchMock.mockResolvedValue([]);

    await getGameHistory({ playerAlias: "el rey&co" });
    expect(apiFetchMock).toHaveBeenCalledWith("/api/player/games/history?playerAlias=el+rey%26co");
  });

  it("returns the history entries and propagates errors", async () => {
    const entries = [{ gameId: 1 }];
    apiFetchMock.mockResolvedValueOnce(entries);
    await expect(getGameHistory()).resolves.toBe(entries);

    const error = new Error("HTTP 500");
    apiFetchMock.mockRejectedValueOnce(error);
    await expect(getGameHistory()).rejects.toBe(error);
  });
});
