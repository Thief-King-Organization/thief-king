import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";

export type CreateGameRequest = {
    maxJugadores: number;
    numRondas: number;
    esPrivada: boolean;
    scoringMethod?: string;
};

export type CreateGameResponse = {
    id: number;
};

export type PublicGame = {
    id: number;
    maxJugadores: number;
    numRondas: number;
    jugadoresActuales: number;
    anfitrion: string;
    scoringMethod?: string;
};

export function createGame(req: CreateGameRequest) {
    return apiFetch<CreateGameResponse>(API_ENDPOINTS.GAMES.CREATE, {
        method: "POST",
        body: JSON.stringify(req),
    });
}

export function getPublicGames() {
    return apiFetch<PublicGame[]>(API_ENDPOINTS.GAMES.PUBLIC);
}

export function joinGame(id: number) {
    return apiFetch<void>(API_ENDPOINTS.GAMES.JOIN(id), {
        method: "POST",
    });
}

export function joinGameByCode(codigo: string) {
    return apiFetch<{ gameId: number}>(API_ENDPOINTS.GAMES.JOIN_BY_CODE, {
        method: "POST",
        body: JSON.stringify({ codigo }),
    });
}