import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";

export type CreateGameRequest = {
    maxJugadores: number;
    esPrivada: boolean;
};

export type CreateGameResponse = {
    id: number;
};

export type PublicGame = {
    id: number;
    maxJugadores: number;
    jugadoresActuales: number;
}

export function createGame(req: CreateGameRequest) {
    return apiFetch<CreateGameResponse>(API_ENDPOINTS.GAMES.CREATE, {
        method: "POST",
        body: JSON.stringify(req),
    });
}

export function getPublicGames() {
    return apiFetch<PublicGame[]>(API_ENDPOINTS.GAMES.GET);
}