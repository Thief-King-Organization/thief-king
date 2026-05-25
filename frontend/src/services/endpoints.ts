export const API_ENDPOINTS = {
    AUTH: {
        REGISTER: "/api/auth/register",
        LOGIN: "/api/auth/login",
    },
    PLAYER: {
        GET_PROFILE: "/api/player/profile",
        UPDATE_PROFILE: "/api/player/profile",
        CHANGE_PASSWORD: "/api/player/password",
        DELETE_ACCOUNT: "/api/player",
        GET_HISTORY: "/api/player/games/history",
        GET_STATS: "/api/player/stats",
    },
    GAMES: {
        CREATE: "/api/games",
        PUBLIC: "/api/games/public",
        JOIN: (id: number) => `/api/games/${id}/join`,
        JOIN_BY_CODE: "/api/games/join-by-code",
        HAND: (id: number) => `/api/games/${id}/hand`,
    },
    LOBBY: {
        GET: (id: number) => `/api/games/${id}/lobby`,
        LEAVE_LOBBY: (id: number) => `/api/games/${id}/leave_lobby`,
        START: (id: number) => `/api/games/${id}/start`,
        ACTIVE: "/api/games/active",
        LEAVE_GAME: (id: number) => `/api/games/${id}/leave_game`,
    },
} as const;