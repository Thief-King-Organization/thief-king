import type { AchievementDTO } from "../../services/user";

type StatCardProps = {
    label: string;
    value: string | number;
    featured?: boolean;
};

export function StatCard({ label, value, featured = false }: StatCardProps) {
    return (
        <article className={`player-stat-card ${featured ? "featured" : ""}`}>
            <span className="player-stat-label">{label}</span>
            <strong className="player-stat-value">{value}</strong>
        </article>
    );
}

type AchievementCardProps = {
    achievement: AchievementDTO;
};

export function AchievementCard({ achievement }: AchievementCardProps) {
    return (
        <article
            className={`player-achievement-card ${
                achievement.unlocked ? "unlocked" : "locked"
            }`}
        >
            <span className="player-achievement-icon">
                {achievement.unlocked
                    ? getAchievementIcon(achievement.icon)
                    : "🔒"}
            </span>

            <div className="player-achievement-content">
                <strong>{achievement.title}</strong>
                <span>{achievement.description}</span>
            </div>
        </article>
    );
}

export function PlayerStatsLoading() {
    return (
        <main className="player-stats-page">
            <p className="player-stats-loading">
                Consultando tu historial de golpes...
            </p>
        </main>
    );
}

type PlayerStatsErrorProps = {
    message: string;
    onRetry: () => void;
    onBack: () => void;
};

export function PlayerStatsError({
    message,
    onRetry,
    onBack,
}: PlayerStatsErrorProps) {
    return (
        <main className="player-stats-page">
            <section className="player-stats-error">
                <div className="player-stats-error-icon">⚠</div>
                <h1>No se pudieron cargar las estadísticas</h1>
                <p>{message}</p>

                <div className="player-stats-error-actions">
                    <button
                        type="button"
                        className="player-stats-action-btn"
                        onClick={onRetry}
                    >
                        Reintentar
                    </button>

                    <button
                        type="button"
                        className="player-stats-back-btn static"
                        onClick={onBack}
                    >
                        ← Volver al perfil
                    </button>
                </div>
            </section>
        </main>
    );
}

function getAchievementIcon(icon: string): string {
    if (icon === "crown") return "♛";
    if (icon === "coins") return "💰";
    if (icon === "dagger") return "🗡";
    if (icon === "trophy") return "🏆";
    if (icon === "mask") return "🎭";
    if (icon === "scroll") return "📜";

    return "✦";
}