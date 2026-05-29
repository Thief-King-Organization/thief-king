import { useCallback, useEffect, useRef, useState } from "react";
import { getGameHistory } from "../services/history";
import type { GameHistoryDTO, HistoryFilters } from "../services/history";

export type Status = "idle" | "loading" | "ready" | "error";

export function useHistory() {
    const [games, setGames] = useState<GameHistoryDTO[]>([]);
    const [status, setStatus] = useState<Status>("idle");
    const [error, setError] = useState<string | null>(null);
    const [filters, setFilters] = useState<HistoryFilters>({});
    const fetchIdRef = useRef(0);

    const fetchHistory = useCallback(async (activeFilters: HistoryFilters) => {
        const id = ++fetchIdRef.current;
        setStatus("loading");
        setError(null);

        try {
            const data = await getGameHistory(activeFilters);
            if (id === fetchIdRef.current) {
                setGames(data);
                setStatus("ready");
            }
        } catch (err: unknown) {
            if (id === fetchIdRef.current) {
                const message =
                    err instanceof Error ? err.message : "Error al cargar el historial.";
                setError(message);
                setStatus("error");
            }
        }
    }, []);

    useEffect(() => {
        // Fetch-on-mount and refetch-on-filter-change with race-condition guard (fetchIdRef).
        // eslint-disable-next-line react-hooks/set-state-in-effect
        fetchHistory(filters);
    }, [filters, fetchHistory]);

    const refetch = useCallback(() => {
        fetchHistory(filters);
    }, [filters, fetchHistory]);

    const setFromDate = useCallback((from: string) => {
        setFilters((prev) => ({ ...prev, from: from || undefined }));
    }, []);

    const setToDate = useCallback((to: string) => {
        setFilters((prev) => ({ ...prev, to: to || undefined }));
    }, []);

    const setPlayerAlias = useCallback((alias: string) => {
        setFilters((prev) => ({ ...prev, playerAlias: alias || undefined }));
    }, []);

    return {
        games,
        status,
        error,
        filters,
        setFilters,
        refetch,
        setFromDate,
        setToDate,
        setPlayerAlias,
    };
}
