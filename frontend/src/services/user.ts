import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";
import type { ProfileResponse } from "./auth";

export type AchievementDTO = {
    code: string;
    title: string;
    description: string;
    icon: string;
    unlocked: boolean;
};

export type PlayerStatsDTO = {
    gamesPlayed: number;
    gamesWon: number;
    winRate: number;
    bestScore: number;
    averageScore: number;
    podiumsTotal: number;
    achievements: AchievementDTO[];
};

export function getPlayerStats() {
    return apiFetch<PlayerStatsDTO>(API_ENDPOINTS.PLAYER.GET_STATS);
}

export function getProfile() {
    return apiFetch<ProfileResponse>(API_ENDPOINTS.PLAYER.GET_PROFILE);
}