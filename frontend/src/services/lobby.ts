import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";

export type PlayerInLobby = {
    alias: string;
    esAnfitrion: boolean;
};

export type LobbyData = {
    id: number;
    maxJugadores: number;
    numRondas: number;
    esPrivada: boolean;
    codigo: string | null;
    estado: string;
    anfitrion: string;
    scoringMethod?: string;
    jugadores: PlayerInLobby[];
};

export function getLobby(id: number) {
    return apiFetch<LobbyData>(API_ENDPOINTS.LOBBY.GET(id));
}

export function leaveLobby(id: number) {
    return apiFetch<void>(API_ENDPOINTS.LOBBY.LEAVE_LOBBY(id), {
        method: "POST",
        skipAuthLogout: true,
    });
}

export function getActiveLobby() {
    return apiFetch<{ id: number }>(API_ENDPOINTS.LOBBY.ACTIVE, {
      skipAuthLogout: true,
    });
}

export function startGame(id: number) {
    return apiFetch<void>(API_ENDPOINTS.LOBBY.START(id), { method: "POST" });
}
