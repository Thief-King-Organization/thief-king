import { Client } from "@stomp/stompjs";

const WS_BASE_URL = import.meta.env.VITE_WS_URL ?? "http://localhost:8080";

function toWs(url: string) {
  return url.replace("http://", "ws://").replace("https://", "wss://");
}

export function createStompClient() {
  return new Client({
    brokerURL: `${toWs(WS_BASE_URL)}/ws`,
    reconnectDelay: 2000,
  });
}
