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
    },
    GAMES: {
        CREATE: "/api/games", 
        GET: "/api/games/public",
    }
} as const;