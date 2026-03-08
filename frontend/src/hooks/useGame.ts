import { useCallback, useEffect, useState } from "react";
import { createStompClient } from "../realtime/stompClient";
import { getMyHand, type HandDTO, type RoundEventDTO } from "../services/game";

type Phase = "shuffling" | "table";

export function useGame(gameId: number) {
  const [phase, setPhase] = useState<Phase>("shuffling");
  const [statusText, setStatusText] = useState("Se están barajando las cartas...");
  const [hand, setHand] = useState<HandDTO | null>(null);
  const [loadingHand, setLoadingHand] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadHand = useCallback(async () => {
    try {
      setLoadingHand(true);
      const data = await getMyHand(gameId);
      setHand(data);
      setPhase("table");
      setError(null);
    } catch (err) {
      console.error(err);
      setError("No se pudo cargar tu mano.");
    } finally {
      setLoadingHand(false);
    }
  }, [gameId]);

  useEffect(() => {
    const client = createStompClient();

    client.onConnect = () => {
      client.subscribe(`/topic/game/${gameId}/round`, async (msg) => {
        try {
          const event: RoundEventDTO = JSON.parse(msg.body);

          if (event.fase === "SHUFFLING") {
            setPhase("shuffling");
            setStatusText("Se están barajando las cartas...");
            return;
          }

          if (event.fase === "DEALT") {
            setStatusText("Repartiendo cartas...");
            await loadHand();
          }
        } catch (err) {
          console.error("Error procesando evento de ronda", err);
          setError("Hubo un problema actualizando la partida.");
        }
      });
    };

    client.onStompError = (frame) => {
      console.error("Broker error:", frame.headers["message"]);
      console.error("Detalles:", frame.body);
      setError("Error en la conexión en tiempo real.");
    };

    client.onWebSocketError = (event) => {
      console.error("WebSocket error", event);
      setError("No se pudo conectar al WebSocket.");
    };

    client.activate();

    return () => {
      client.deactivate();
    };
  }, [gameId, loadHand]);

  return {
    phase,
    statusText,
    hand,
    loadingHand,
    error,
  };
}