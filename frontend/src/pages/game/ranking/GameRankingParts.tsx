import type { RoundScoreDTO } from "../../../services/game";

type AchievementCardProps = {
    icon: string;
    title: string;
    player: string;
    value: string;
};

export function AchievementCard({
    icon,
    title,
    player,
    value,
}: AchievementCardProps) {
    return (
        <article className="ranking-achievement-card">
            <span className="ranking-achievement-icon">{icon}</span>

            <div className="ranking-achievement-content">
                <span className="ranking-achievement-title">{title}</span>
                <strong>{player}</strong>
                <span className="ranking-achievement-value">{value}</span>
            </div>
        </article>
    );
}

type TopPlayerProps = {
  player: RoundScoreDTO;
  position: 1 | 2 | 3;
  revealed: boolean;
};

export function TopPlayer({ player, position, revealed }: TopPlayerProps) {
  return (
    <article className={`top-player top-player--${position} ${revealed ? "top-player--revealed" : ""}`}>
      <div className="top-player-avatar">
        {position === 1 && <span className="winner-crown">♛</span>}
        <span className="top-player-position">{position}</span>
      </div>

      <div className="top-player-info">
        <span className="top-player-name">{player.alias}</span>
        <span className="top-player-score">{player.accumulatedScore} pts</span>
      </div>
    </article>
  );
}