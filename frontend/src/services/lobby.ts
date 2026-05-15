import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";

export type PlayerInLobby = {
    alias: string;
    isHost: boolean;
};

export type LobbyData = {
    id: number;
    maxPlayers: number;
    isPrivate: boolean;
    code: string | null;
    state: string;
    host: string;
    players: PlayerInLobby[];
};

export function getLobby(id: number) {
    return apiFetch<LobbyData>(API_ENDPOINTS.LOBBY.GET(id));
}

export function leaveLobby(id: number) {
    return apiFetch<void>(API_ENDPOINTS.LOBBY.LEAVE(id), {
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
