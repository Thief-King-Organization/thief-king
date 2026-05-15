import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";

export type CreateGameRequest = {
    maxPlayers: number;
    isPrivate: boolean;
};

export type CreateGameResponse = {
    id: number;
};

export type PublicGameDTO = {
    id: number;
    maxPlayers: number;
    currentPlayers: number;
    host: string;
    scoringMethod: string;
};

export function createGame(req: CreateGameRequest) {
    return apiFetch<CreateGameResponse>(API_ENDPOINTS.GAMES.CREATE, {
        method: "POST",
        body: JSON.stringify(req),
    });
}

export function getPublicGames() {
    return apiFetch<PublicGameDTO[]>(API_ENDPOINTS.GAMES.PUBLIC);
}

export function joinGame(id: number) {
    return apiFetch<void>(API_ENDPOINTS.GAMES.JOIN(id), {
        method: "POST",
    });
}

export function joinGameByCode(code: string) {
    return apiFetch<{ gameId: number}>(API_ENDPOINTS.GAMES.JOIN_BY_CODE, {
        method: "POST",
        body: JSON.stringify({ code: code }),
    });
}