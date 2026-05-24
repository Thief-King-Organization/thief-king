import { useNavigate } from "react-router-dom";
import { PATHS } from "../../routes/paths";
import { usePlayerStats } from "../../hooks/usePlayersStats";
import { AchievementCard, PlayerStatsError, PlayerStatsLoading, StatCard } from "./PlayerStatsParts";

import "../../styles/player-stats.css";

export default function PlayerStats() {
    const navigate = useNavigate();
    const { stats, status, error, refetch } = usePlayerStats();

    if (status === "loading" || status === "idle") {
        return <PlayerStatsLoading />;
    }

    if (status === "error" || !stats) {
        return (
            <PlayerStatsError
                message={error ?? "No se pudieron cargar las estadísticas."}
                onRetry={refetch}
                onBack={() => navigate(PATHS.PROFILE)}
            />
        );
    }

    const unlockedAchievements = stats.achievements.filter(
        (achievement) => achievement.unlocked
    );

    const achievementProgress =
        stats.achievements.length === 0
            ? 0
            : (unlockedAchievements.length / stats.achievements.length) * 100;

    return (
        <main className="player-stats-page">
            <button
                type="button"
                className="stats-back-profile-btn"
                onClick={() => navigate(PATHS.PROFILE)}
            >
                ← VOLVER AL PERFIL
            </button>

            <button
                type="button"
                className="stats-back-home-btn"
                onClick={() => navigate(PATHS.HOME)}
            >
                VOLVER A LA GUARIDA
            </button>

            <section className="player-stats-shell">
                <header className="player-stats-hero">
                    <span className="player-stats-kicker">
                        Registro del ladrón
                    </span>

                    <h1>Estadísticas y logros</h1>

                    <p>
                        Consulta tus golpes, victorias, mejores resultados y los
                        hitos desbloqueados dentro del gremio.
                    </p>
                </header>

                <section className="player-stats-feature-grid">
                    <StatCard label="Victorias" value={stats.gamesWon} featured />
                    <StatCard
                        label="Tasa de victoria"
                        value={`${stats.winRate.toFixed(1)}%`}
                        featured
                    />
                    <StatCard
                        label="Mejor puntuación"
                        value={stats.bestScore}
                        featured
                    />
                </section>

                <section className="player-stats-grid secondary">
                    <StatCard
                        label="Partidas jugadas"
                        value={stats.gamesPlayed}
                    />
                    <StatCard
                        label="Puntuación media"
                        value={stats.averageScore.toFixed(1)}
                    />
                    <StatCard label="Podios" value={stats.podiumsTotal} />
                </section>

                <section className="player-achievements-section">
                    <div className="player-achievements-header">
                        <div>
                            <span className="player-stats-kicker">Trofeos</span>
                            <h2>Logros del jugador</h2>
                        </div>

                        <span className="player-achievements-count">
                            {unlockedAchievements.length}/{stats.achievements.length}
                        </span>
                    </div>

                    <div className="player-achievements-progress">
                        <div
                            className="player-achievements-progress-fill"
                            style={{ width: `${achievementProgress}%` }}
                        />
                    </div>

                    <div className="player-achievements-grid">
                        {stats.achievements.map((achievement) => (
                            <AchievementCard
                                key={achievement.code}
                                achievement={achievement}
                            />
                        ))}
                    </div>
                </section>
            </section>
        </main>
    );
}