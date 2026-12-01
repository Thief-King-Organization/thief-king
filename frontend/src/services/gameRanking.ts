import { getFinalRanking } from "./game";

export function getAchievementIcon(title: string): string {
    if (title === "Maestro de bazas") return "⚔";
    if (title === "Mayor botín") return "💰";
    if (title === "Rey del desastre") return "☠";
    return "✦";
}

export async function loadRankingWithRetry(gameId: number) {
    const MAX_ATTEMPTS = 8;
    const RETRY_DELAY_MS = 500;

    let lastData: Awaited<ReturnType<typeof getFinalRanking>> | null = null;
    let lastError: unknown = null;

    for (let attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
        try {
            const data = await getFinalRanking(gameId);

            const hasRanking =
                Array.isArray(data.finalScores) &&
                data.finalScores.length > 0;

            if (hasRanking) {
                return data;
            }

            lastData = data;
            lastError = null;
        } catch (error) {
            // The results may still be being saved when the game finishes; retry
            // transient failures, but not authentication errors.
            const status = (error as { status?: number }).status;
            if (status === 401 || status === 403) {
                throw error;
            }
            lastError = error;
        }

        if (attempt < MAX_ATTEMPTS) {
            await new Promise((resolve) =>
                window.setTimeout(resolve, RETRY_DELAY_MS)
            );
        }
    }

    if (lastData) {
        return lastData;
    }
    throw lastError;
}