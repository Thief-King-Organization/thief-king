import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";

const ClientMock = vi.hoisted(() =>
  vi.fn(function (this: { config: unknown }, config: unknown) {
    this.config = config;
  }),
);

vi.mock("@stomp/stompjs", () => ({ Client: ClientMock }));

async function loadModule() {
  vi.resetModules();
  return import("./stompClient");
}

describe("createStompClient", () => {
  beforeEach(() => {
    ClientMock.mockClear();
  });

  afterEach(() => {
    vi.unstubAllEnvs();
  });

  it("defaults to ws://localhost:8080/ws with a 2s reconnect delay when VITE_WS_URL is unset", async () => {
    vi.stubEnv("VITE_WS_URL", undefined);
    const { createStompClient } = await loadModule();

    const client = createStompClient();

    expect(ClientMock).toHaveBeenCalledTimes(1);
    expect(ClientMock).toHaveBeenCalledWith({
      brokerURL: "ws://localhost:8080/ws",
      reconnectDelay: 2000,
    });
    expect(client).toBeInstanceOf(ClientMock);
  });

  it("converts an http:// base URL to ws://", async () => {
    vi.stubEnv("VITE_WS_URL", "http://example.com:9000");
    const { createStompClient } = await loadModule();

    createStompClient();

    expect(ClientMock).toHaveBeenCalledWith({
      brokerURL: "ws://example.com:9000/ws",
      reconnectDelay: 2000,
    });
  });

  it("converts an https:// base URL to wss://", async () => {
    vi.stubEnv("VITE_WS_URL", "https://thief.example.com");
    const { createStompClient } = await loadModule();

    createStompClient();

    expect(ClientMock).toHaveBeenCalledWith({
      brokerURL: "wss://thief.example.com/ws",
      reconnectDelay: 2000,
    });
  });

  it("keeps an already-ws URL unchanged", async () => {
    vi.stubEnv("VITE_WS_URL", "ws://host");
    const { createStompClient } = await loadModule();

    createStompClient();

    expect(ClientMock).toHaveBeenCalledWith({
      brokerURL: "ws://host/ws",
      reconnectDelay: 2000,
    });
  });

  it("returns a new client instance on every call", async () => {
    vi.stubEnv("VITE_WS_URL", undefined);
    const { createStompClient } = await loadModule();

    const a = createStompClient();
    const b = createStompClient();

    expect(a).not.toBe(b);
    expect(ClientMock).toHaveBeenCalledTimes(2);
  });
});
