export const PATHS = {
    LOGIN: "/login",
    REGISTER: "/register",
    HOME: "/home",
    PROFILE: "/profile",
    LOBBY: "/lobby/:gameId",
    GAMES: "/games/public",
    GAME: "/game/:gameId",
    RANKING: "/game/:gameId/ranking",
    HISTORY: "/player/games/history",
    STATS: "/player/stats",
} as const;