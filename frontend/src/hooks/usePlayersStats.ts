import { useCallback, useEffect, useRef, useState } from "react";
import { getPlayerStats, type PlayerStatsDTO } from "../services/user";

export type PlayerStatsStatus = "idle" | "loading" | "ready" | "error";

export function usePlayerStats() {
    const [stats, setStats] = useState<PlayerStatsDTO | null>(null);
    const [status, setStatus] = useState<PlayerStatsStatus>("idle");
    const [error, setError] = useState<string | null>(null);
    const fetchIdRef = useRef(0);

    const fetchStats = useCallback(async () => {
        const id = ++fetchIdRef.current;

        setStatus("loading");
        setError(null);

        try {
            const data = await getPlayerStats();

            if (id === fetchIdRef.current) {
                setStats(data);
                setStatus("ready");
            }
        } catch (err) {
            if (id === fetchIdRef.current) {
                setError(
                    err instanceof Error
                        ? err.message
                        : "Error al cargar estadísticas."
                );
                setStatus("error");
            }
        }
    }, []);

    useEffect(() => {
        // Fetch-on-mount with race-condition guard (fetchIdRef).
        // eslint-disable-next-line react-hooks/set-state-in-effect
        void fetchStats();
    }, [fetchStats]);

    return {
        stats,
        status,
        error,
        refetch: fetchStats,
    };
}