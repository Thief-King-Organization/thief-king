import { getFinalRanking } from "./game";

export function getAchievementIcon(title: string): string {
    if (title === "Maestro de bazas") return "⚔";
    if (title === "Mayor botín") return "💰";
    if (title === "Rey del desastre") return "☠";
    return "✦";
}

export async function loadRankingWithRetry(gameId: number) {
    const MAX_ATTEMPTS = 5;
    const RETRY_DELAY_MS = 400;

    for (let attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
        const data = await getFinalRanking(gameId);

        const hasRanking =
            Array.isArray(data.finalScores) &&
            data.finalScores.length > 0;

        if (hasRanking) {
            return data;
        }

        if (attempt < MAX_ATTEMPTS) {
            await new Promise((resolve) =>
                window.setTimeout(resolve, RETRY_DELAY_MS)
            );
        }
    }

    return getFinalRanking(gameId);
}