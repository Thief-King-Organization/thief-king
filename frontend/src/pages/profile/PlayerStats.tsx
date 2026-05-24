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

    return (
        <main className="player-stats-page">
            <button
                type="button"
                className="player-stats-back-btn"
                onClick={() => navigate(PATHS.PROFILE)}
            >
                ← VOLVER AL PERFIL
            </button>

            <section className="player-stats-hero">
                <span className="player-stats-kicker">Registro del ladrón</span>
                <h1>Estadísticas y logros</h1>
                <p>
                    Consulta tu progreso global, tus mejores golpes y los hitos
                    desbloqueados durante tus partidas.
                </p>
            </section>

            <section className="player-stats-grid">
                <StatCard label="Partidas jugadas" value={stats.gamesPlayed} />
                <StatCard label="Victorias" value={stats.gamesWon} />
                <StatCard label="Win rate" value={`${stats.winRate.toFixed(1)}%`} />
                <StatCard label="Mejor puntuación" value={stats.bestScore} />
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

                <div className="player-achievements-grid">
                    {stats.achievements.map((achievement) => (
                        <AchievementCard
                            key={achievement.code}
                            achievement={achievement}
                        />
                    ))}
                </div>
            </section>
        </main>
    );
}