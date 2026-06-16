import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";

export type PlayerResultDTO = {
    alias: string;
    ranking: number;
    finalScore: number;
};

export type GameHistoryDTO = {
    gameId: number;
    endDate: string;
    scoringMethod: string;
    numRounds: number;
    myRanking: number;
    myScore: number;
    participants: PlayerResultDTO[];
    achievements: RankingAchievementDTO[];
};

export type HistoryFilters = {
    from?: string;
    to?: string;
    playerAlias?: string;
};

export type RankingAchievementDTO = {
    title: string;
    alias: string;
    value: number;
    description: string;
};

export async function getGameHistory(filters?: HistoryFilters): Promise<GameHistoryDTO[]> {
    const params = new URLSearchParams();
    if (filters?.from) params.set("from", filters.from);
    if (filters?.to) params.set("to", filters.to);
    if (filters?.playerAlias) params.set("playerAlias", filters.playerAlias);

    const qs = params.toString();
    return apiFetch<GameHistoryDTO[]>(
        API_ENDPOINTS.PLAYER.GET_HISTORY + (qs ? `?${qs}` : "")
    );
}
