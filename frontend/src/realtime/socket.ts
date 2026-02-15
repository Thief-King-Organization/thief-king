import { io, Socket } from "socket.io-client";

let socket: Socket | null = null;

export function getSocket(): Socket {
  if (!socket) {
    socket = io(import.meta.env.VITE_WS_URL, {
      transports: ["websocket"],
      withCredentials: true,
      autoConnect: true,
    });
  }
  return socket;
}
