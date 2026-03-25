import { useCallback, useEffect, useRef, useState } from "react";
import { createStompClient } from "../realtime/stompClient";
import { getTableState, type RoundEventDTO, type TableStateDTO } from "../services/game";

export function useGame(gameId: number) {
  const [tableState, setTableState] = useState<TableStateDTO | null>(null);
  const [loading, setLoading] = useState(true);
  const [roundEvent, setRoundEvent] = useState<RoundEventDTO | null>(null);
  const [bettingPhaseJustStarted, setBettingPhaseJustStarted] = useState(false);
  
  const bettingTimeoutRef = useRef<number | null>(null);

  const loadState = useCallback(async () => {
    try {
      const state = await getTableState(gameId);
      setTableState(state);
    } finally {
      setLoading(false);
    }
  }, [gameId]);

  useEffect(() => {
    void loadState();
  }, [loadState]);

  useEffect(() => {
    const client = createStompClient();

    client.onConnect = () => {
      client.subscribe(`/topic/game/${gameId}/round`, async (msg) => {
        const event: RoundEventDTO = JSON.parse(msg.body);
        setRoundEvent(event);

        if (event.fase === "DEALT" || event.fase === "BIDS") {
          await loadState();
        }

        if (event.fase === "BIDS") {
          setBettingPhaseJustStarted(true);

          if (bettingTimeoutRef.current) {
            window.clearTimeout(bettingTimeoutRef.current);
          }

          bettingTimeoutRef.current = window.setTimeout(() => {
            setBettingPhaseJustStarted(false);
          }, 4500);
        }
      });
    };

    client.activate();

    return () => {
      if (bettingTimeoutRef.current) {
        window.clearTimeout(bettingTimeoutRef.current);
      }
      client.deactivate();
    };
  }, [gameId, loadState]);

  return {
    tableState,
    loading,
    roundEvent,
    bettingPhaseJustStarted,
    reload: loadState,
  };
}