import React, { useState } from "react";
import type { GameHistoryDTO, RankingAchievementDTO } from "../../services/history";
import { SCORING_LABEL } from "../../constants/scoring";

interface FiltersProps {
    from: string;
    to: string;
    playerAlias: string;
    onFromChange: (v: string) => void;
    onToChange: (v: string) => void;
    onAliasChange: (v: string) => void;
    onSearch: () => void;
    onReset: () => void;
}

export const HistoryFilters: React.FC<FiltersProps> = ({
    from,
    to,
    playerAlias,
    onFromChange,
    onToChange,
    onAliasChange,
    onSearch,
    onReset,
}) => (
    <div className="history-filters">
        <div className="history-filter-group">
            <label className="history-filter-label">Desde</label>
            <input
                className="history-filter-input"
                type="date"
                value={from}
                onChange={(e) => onFromChange(e.target.value)}
            />
        </div>

        <div className="history-filter-group">
            <label className="history-filter-label">Hasta</label>
            <input
                className="history-filter-input"
                type="date"
                value={to}
                onChange={(e) => onToChange(e.target.value)}
            />
        </div>

        <div className="history-filter-group">
            <label className="history-filter-label">Participante</label>
            <input
                className="history-filter-input"
                type="text"
                value={playerAlias}
                onChange={(e) => onAliasChange(e.target.value)}
                placeholder="Alias..."
            />
        </div>

        <div className="history-filter-actions">
            <button className="history-btn-search" onClick={onSearch}>
                Buscar
            </button>
            <button className="history-btn-reset" onClick={onReset}>
                Limpiar
            </button>
        </div>
    </div>
);

interface GameCardProps {
    game: GameHistoryDTO;
}

export const GameCard: React.FC<GameCardProps> = ({ game }) => {
    const [isExpanded, setIsExpanded] = useState(false);

    const dateStr = new Date(game.endDate).toLocaleDateString("es-ES", {
        year: "numeric",
        month: "long",
        day: "numeric",
    });

    return (
        <div className={`history-card ${isExpanded ? "expanded" : ""}`}>
            <button
                type="button"
                className="history-card-header"
                onClick={() => setIsExpanded((prev) => !prev)}
            >
                <span className="history-card-date">{dateStr}</span>

                <span className="history-card-method">
                    {SCORING_LABEL[game.scoringMethod] ?? game.scoringMethod}
                </span>

                <span className="history-card-rounds">
                    {game.numRounds ?? 10} rondas
                </span>

                <span className={`history-card-arrow ${isExpanded ? "open" : ""}`}>
                    ▾
                </span>
            </button>

            {isExpanded && (
                <>
                    <div className="history-card-body">
                        <div className="history-card-stat">
                            <span className="history-stat-label">Tu puesto</span>
                            <span className="history-stat-value"># {game.myRanking}</span>
                        </div>

                        <div className="history-card-stat">
                            <span className="history-stat-label">Tu puntuación</span>
                            <span className="history-stat-value">{game.myScore}</span>
                        </div>
                    </div>

                    <div className="history-participants">
                        <span className="history-participants-label">
                            Participantes
                        </span>

                        <table className="history-participants-table">
                            <thead>
                                <tr>
                                    <th>#</th>
                                    <th>Alias</th>
                                    <th>Puntos</th>
                                </tr>
                            </thead>

                            <tbody>
                                {[...game.participants]
                                    .sort((a, b) => a.ranking - b.ranking)
                                    .map((p) => {
                                        const achievements = getPlayerAchievements(game.achievements, p.alias);

                                        return (
                                            <tr key={`${game.gameId}-${p.ranking}-${p.alias}`}>
                                                <td>{p.ranking}</td>

                                                <td>
                                                    <div className="history-player-alias-cell">
                                                        <span>{p.alias}</span>

                                                        {achievements.map((achievement) => (
                                                            <div
                                                                key={`${p.alias}-${achievement.title}`}
                                                                className="history-achievement-wrapper"
                                                            >
                                                                <button
                                                                    type="button"
                                                                    className="history-achievement-badge"
                                                                >
                                                                    {getAchievementIcon(achievement.title)}
                                                                </button>

                                                                <div className="history-achievement-tooltip">
                                                                    <span className="history-achievement-tooltip-title">
                                                                        {achievement.title}
                                                                    </span>

                                                                    <span className="history-achievement-tooltip-player">
                                                                        {achievement.alias}
                                                                    </span>

                                                                    <span className="history-achievement-tooltip-value">
                                                                        {achievement.value} {achievement.description}
                                                                    </span>
                                                                </div>
                                                            </div>
                                                        ))}
                                                    </div>
                                                </td>

                                                <td>{p.finalScore}</td>
                                            </tr>
                                        );
                                    })}
                            </tbody>
                        </table>
                    </div>
                </>
            )}
        </div>
    );
};

export const HistoryEmpty: React.FC = () => (
    <div className="history-empty">
        <div className="history-empty-icon">📜</div>
        <div className="history-empty-title">No hay golpes registrados</div>
        <div className="history-empty-text">
            Aún no has participado en ninguna partida.
            <br />
            ¡Únete a una sala o crea tu propio golpe!
        </div>
    </div>
);

interface ErrorProps {
    message: string;
    onRetry: () => void;
}

export const HistoryError: React.FC<ErrorProps> = ({ message, onRetry }) => (
    <div className="history-error">
        <div className="history-error-icon">⚠️</div>
        <div className="history-error-text">{message}</div>
        <button className="history-btn-retry" onClick={onRetry}>
            Reintentar
        </button>
    </div>
);

function getPlayerAchievements(
    achievements: RankingAchievementDTO[] | undefined,
    alias: string
): RankingAchievementDTO[] {
    return achievements?.filter(
        (achievement: RankingAchievementDTO) => achievement.alias === alias
    ) ?? [];
}

function getAchievementIcon(title: string): string {
    if (title === "Maestro de bazas") return "⚔";
    if (title === "Mayor botín") return "💰";
    if (title === "Rey del desastre") return "☠";
    return "✦";
}
