import { useEffect, useRef, useState } from "react";
import type { Dispatch, SetStateAction } from "react";
import { Client } from "@stomp/stompjs";
import { createStompClient } from "../realtime/stompClient";
import type { PublicGameDTO } from "../services/games";
import { getPublicGames } from "../services/games";

type Status = "idle" | "loading" | "ready" | "error";

function addGame(created: PublicGameDTO, prev: PublicGameDTO[]): PublicGameDTO[] {
  return prev.some((g) => g.id === created.id) ? prev : [created, ...prev];
}

function replaceGame(updated: PublicGameDTO, prev: PublicGameDTO[]): PublicGameDTO[] {
  return prev.map((g) => (g.id === updated.id ? updated : g));
}

function handleCreated(
  msg: { body: string },
  setGames: Dispatch<SetStateAction<PublicGameDTO[]>>,
) {
  const created: PublicGameDTO = JSON.parse(msg.body);
  setGames((prev) => addGame(created, prev));
}

function handleUpdated(
  msg: { body: string },
  setGames: Dispatch<SetStateAction<PublicGameDTO[]>>,
) {
  const updated: PublicGameDTO = JSON.parse(msg.body);
  setGames((prev) => replaceGame(updated, prev));
}

function removeGame(id: number, prev: PublicGameDTO[]): PublicGameDTO[] {
  return prev.filter((g) => g.id !== id);
}

function handleRemoved(
  msg: { body: string },
  setGames: Dispatch<SetStateAction<PublicGameDTO[]>>,
) {
  const payload = JSON.parse(msg.body) as { id: number };
  setGames((prev) => removeGame(payload.id, prev));
}

function deactivateQuietly(client: Client) {
  client.deactivate().catch(() => {
    // ignore deactivation errors during cleanup
  });
}


export function usePublicGames() {
  const [games, setGames] = useState<PublicGameDTO[]>([]);
  const [status, setStatus] = useState<Status>("idle");
  const [wsConnected, setWsConnected] = useState(false);

  const clientRef = useRef<Client | null>(null);

  useEffect(() => {
    let cancelled = false;

    async function loadSnapshot() {
      setStatus("loading");
      try {
        const snapshot = await getPublicGames();
        if (!cancelled) {
          setGames(snapshot);
          setStatus("ready");
        }
      } catch (e){
        console.error("Snapshot /api/games/public falló:", e);
        if (!cancelled) setStatus("error");
      }
    }

    loadSnapshot();

    const client = createStompClient();

    client.onConnect = () => {
      if (cancelled) return;
      setWsConnected(true);
      client.subscribe("/topic/public-games/created", (msg) =>
        handleCreated(msg, setGames),
      );
      client.subscribe("/topic/public-games/updated", (msg) =>
        handleUpdated(msg, setGames),
      );
      client.subscribe("/topic/public-games/removed", (msg) =>
        handleRemoved(msg, setGames),
      );
    };

    client.onDisconnect = () => {
      if (!cancelled) setWsConnected(false);
    };

    client.onStompError = () => {
      if (!cancelled) setWsConnected(false);
    };

    client.activate();
    clientRef.current = client;

    return () => {
      cancelled = true;
      deactivateQuietly(client);
    };
  }, []);

  return { games, status, wsConnected };
}
