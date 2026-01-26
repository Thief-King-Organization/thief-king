export const API_ENDPOINTS = {
    AUTH: {
        REGISTER: "/api/auth/register",
        LOGIN: "/api/auth/login",
        LOGOUT: "/api/auth/logout",
    },
    USER: {
        PROFILE: "/api/user/profile",
        UPDATE: "/api/user/update",
    },
} as const; 
