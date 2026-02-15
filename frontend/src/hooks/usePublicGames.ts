import { useEffect, useRef, useState } from "react";
import { Client } from "@stomp/stompjs";
import { createStompClient } from "../realtime/stompClient";
import type { PublicGame } from "../services/games";
import { getPublicGames } from "../services/games";

type Status = "idle" | "loading" | "ready" | "error";

export function usePublicGames() {
  const [games, setGames] = useState<PublicGame[]>([]);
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

      client.subscribe("/topic/public-games/created", (msg) => {
        const created: PublicGame = JSON.parse(msg.body);
        setGames((prev) => (prev.some((g) => g.id === created.id) ? prev : [created, ...prev]));
      });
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
      try {
        client.deactivate();
      } catch {
        // ignore
      }
    };
  }, []);

  return { games, status, wsConnected };
}
