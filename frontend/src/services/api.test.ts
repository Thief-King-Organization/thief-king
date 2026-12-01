import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { API_BASE_URL, apiFetch } from "./api";
import { LS_TOKEN } from "../auth/authStorage";

function mockFetch(response: Response) {
  const fetchMock = vi.fn().mockResolvedValue(response);
  vi.stubGlobal("fetch", fetchMock);
  return fetchMock;
}

describe("apiFetch", () => {
  beforeEach(() => {
    localStorage.clear();
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("prefixes the base URL and sends JSON headers without a token", async () => {
    const fetchMock = mockFetch(new Response(JSON.stringify({ ok: 1 }), { status: 200 }));

    await expect(apiFetch("/api/x")).resolves.toEqual({ ok: 1 });

    const [url, init] = fetchMock.mock.calls[0];
    expect(url).toBe(`${API_BASE_URL}/api/x`);
    expect(init.headers).toEqual({ "Content-Type": "application/json" });
  });

  it("adds the bearer token from localStorage and keeps custom headers", async () => {
    localStorage.setItem(LS_TOKEN, "abc");
    const fetchMock = mockFetch(new Response("{}", { status: 200 }));

    await apiFetch("/api/x", { method: "POST", headers: { "X-Extra": "1" } });

    const [, init] = fetchMock.mock.calls[0];
    expect(init.method).toBe("POST");
    expect(init.headers).toEqual({
      "Content-Type": "application/json",
      "X-Extra": "1",
      Authorization: "Bearer abc",
    });
  });

  it("returns undefined for 204 No Content", async () => {
    mockFetch(new Response(null, { status: 204 }));
    await expect(apiFetch("/api/x")).resolves.toBeUndefined();
  });

  it("returns undefined for a 200 response with an empty body", async () => {
    mockFetch(new Response("", { status: 200 }));
    await expect(apiFetch("/api/x")).resolves.toBeUndefined();
  });

  it("throws an error carrying the status and JSON body message", async () => {
    mockFetch(
      new Response(JSON.stringify({ message: "Bad bet", code: "E1" }), {
        status: 400,
        headers: { "content-type": "application/json" },
      }),
    );

    await expect(apiFetch("/api/x")).rejects.toMatchObject({
      message: "Bad bet",
      status: 400,
      code: "E1",
    });
  });

  it("falls back to 'HTTP <status>' and exposes a text body as raw", async () => {
    mockFetch(new Response("boom", { status: 500, headers: { "content-type": "text/plain" } }));

    await expect(apiFetch("/api/x")).rejects.toMatchObject({
      message: "HTTP 500",
      status: 500,
      raw: "boom",
    });
  });

  it.each([401, 403])("dispatches auth:logout on %i", async (status) => {
    mockFetch(new Response("", { status }));
    const listener = vi.fn();
    globalThis.addEventListener("auth:logout", listener);

    try {
      await expect(apiFetch("/api/x")).rejects.toMatchObject({ status });
    } finally {
      globalThis.removeEventListener("auth:logout", listener);
    }
    expect(listener).toHaveBeenCalledTimes(1);
  });

  it("does not dispatch auth:logout when skipAuthLogout is set", async () => {
    mockFetch(new Response("", { status: 401 }));
    const listener = vi.fn();
    globalThis.addEventListener("auth:logout", listener);

    try {
      await expect(apiFetch("/api/x", { skipAuthLogout: true })).rejects.toMatchObject({ status: 401 });
    } finally {
      globalThis.removeEventListener("auth:logout", listener);
    }
    expect(listener).not.toHaveBeenCalled();
  });
});
