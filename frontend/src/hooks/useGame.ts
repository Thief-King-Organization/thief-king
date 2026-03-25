import { useEffect, useState } from "react";
import { getTableState, type TableStateDTO } from "../services/game";

export function useGame(gameId: number) {
  const [tableState, setTableState] = useState<TableStateDTO | null>(null);
  const [loading, setLoading] = useState(true);

  async function loadState() {
    try {
      const state = await getTableState(gameId);
      setTableState(state);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadState();
  }, [gameId]);

  return {
    tableState,
    loading,
    reload: loadState,
  };
}