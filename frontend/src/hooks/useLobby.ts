import { useState, useEffect, useCallback, useRef } from "react";
import { getLobby, leaveLobby } from "../services/lobby";
import type { LobbyData } from "../services/lobby";
import { createStompClient } from "../realtime/stompClient";

export function useLobby(gameId: number) {
    const [lobby, setLobby] = useState<LobbyData | null>(null);
    const [loading, setLoading] = useState(true);
    const [leaving, setLeaving] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [kicked, setKicked] = useState(false);
    const hasLeft = useRef(false);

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
                }
            });
        };

        client.activate();
        return () => { client.deactivate(); };
    }, [gameId]);

    const leave = useCallback(async (): Promise<boolean> => {
        setLeaving(true);
        try {
            hasLeft.current = true;
            await leaveLobby(gameId);
            return true;
        } catch {
            hasLeft.current = false;
            setError("Error al abandonar la partida.");
            setLeaving(false);
            return false;
        }
    }, [gameId]);

    return { lobby, loading, leaving, error, kicked, leave };
}
