import { useState, useEffect, useCallback, useRef } from "react";
import { getLobby, leaveLobby } from "../services/lobby";
import type { LobbyData } from "../services/lobby";
import { createStompClient } from "../realtime/stompClient";

function getStatus(err: unknown): number | undefined {
  if (typeof err !== "object" || err === null) return undefined;

  const direct = (err as { status?: unknown }).status;
  if (typeof direct === "number") return direct;

  const resp = (err as { response?: unknown }).response;
  if (typeof resp === "object" && resp !== null) {
    const status = (resp as { status?: unknown }).status;
    if (typeof status === "number") return status;
  }

  return undefined;
}

export function useLobby(gameId: number) {
  const [lobby, setLobby] = useState<LobbyData | null>(null);
  const [loading, setLoading] = useState(true);
  const [leaving, setLeaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [kicked, setKicked] = useState(false);

  const hasLeft = useRef(false);
  const mountedAt = useRef<number>(Date.now());

  const fetchLobby = useCallback(async () => {
    try {
      const data = await getLobby(gameId);
      setLobby(data);
      setError(null);
    } catch {
      setError("No se pudo cargar la sala.");
    } finally {
      setLoading(false);
    }
  }, [gameId]);

  useEffect(() => {
    mountedAt.current = Date.now(); // marca el “montaje real”
    setLoading(true);
    fetchLobby();
  }, [fetchLobby]);

  useEffect(() => {
    const client = createStompClient();

    client.onConnect = () => {
      client.subscribe(`/topic/lobby/${gameId}`, (msg) => {
        const updated: LobbyData = JSON.parse(msg.body);
        setLobby(updated);
      });

      client.subscribe(`/topic/public-games/removed`, (msg) => {
        const removedId = JSON.parse(msg.body);
        if (removedId === gameId) {
          setKicked(true);
          hasLeft.current = true;
        }
      });
    };

    client.activate();
    return () => {
      client.deactivate();
    };
  }, [gameId]);

  // ✅ Auto-leave al salir por back/forward… pero evitando el unmount “fake” de dev
  useEffect(() => {
    return () => {
      if (hasLeft.current) return;

      const aliveMs = Date.now() - mountedAt.current;
      if (aliveMs < 300) {
        // Muy probablemente desmontaje de StrictMode/dev
        return;
      }

      hasLeft.current = true;
      void leaveLobby(gameId).catch(() => {
        // swallow
      });
    };
  }, [gameId]);

  const leave = useCallback(async (): Promise<boolean> => {
    setLeaving(true);
    try {
      hasLeft.current = true;
      await leaveLobby(gameId);
      return true;
    } catch (e: unknown) {
      const status = getStatus(e);
      if (status === 404) return true; // ya estabas fuera => OK

      hasLeft.current = false;
      setError("Error al abandonar la partida.");
      setLeaving(false);
      return false;
    }
  }, [gameId]);

  return { lobby, loading, leaving, error, kicked, leave };
}
