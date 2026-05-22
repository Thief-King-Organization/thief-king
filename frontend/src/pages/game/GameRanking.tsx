import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { getFinalRanking, finishGame, type RoundScoreDTO, type RankingAchievementDTO } from "../../services/game";
import "../../styles/game-ranking.css";

const REVEAL_DELAY = 900;

export default function GameRanking() {
  const { gameId } = useParams();
  const numericGameId = Number(gameId);
  const navigate = useNavigate();

  const [ranking, setRanking] = useState<RoundScoreDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [revealed, setRevealed] = useState<number[]>([]);

  const [achievements, setAchievements] = useState<RankingAchievementDTO[]>([]);

  useEffect(() => {
    async function loadRanking() {
      try {
        const data = await loadRankingWithRetry(numericGameId);

        console.log("Ranking final recibido:", data);

        setRanking(data.finalScores ?? []);
        setAchievements(data.achievements ?? []);
      } catch (error) {
        console.error("Error cargando ranking final:", error);
      } finally {
        setLoading(false);
      }
    }

    void loadRanking();
  }, [numericGameId]);

  useEffect(() => {
    if (ranking.length === 0) return;

    const order = [3, 2, 1, 4];

    const timers = order.map((place, index) => {
      const revealPlace = () => {
        setRevealed((current) => [...current, place]);
      };

      return globalThis.setTimeout(revealPlace, index * REVEAL_DELAY);
    });

    return () => timers.forEach(globalThis.clearTimeout);
  }, [ranking.length]);

  const safeRanking = Array.isArray(ranking) ? ranking : [];
  const first = safeRanking[0];
  const second = safeRanking[1];
  const third = safeRanking[2];
  const rest = safeRanking.slice(3);

  if (loading) {
    return (
      <main className="ranking-page">
        <p className="ranking-loading">Preparando el ranking final...</p>
      </main>
    );
  }

  return (
    <main
      className="ranking-page"
      style={{
        backgroundImage: `
          linear-gradient(rgba(0, 0, 0, 0.58), rgba(0, 0, 0, 0.76)),
          url(/fondo_ranking.png)
        `,
      }}
    >
      <h1 className="ranking-title">Top de ladrones</h1>

      {safeRanking.length === 0 && (
        <p className="ranking-empty">
          No hay puntuaciones
        </p>
      )}

      <section className="ranking-top" aria-label="Podio final">
        
        <div className="ranking-first-slot">
          {first && (
            <TopPlayer player={first} position={1} revealed={revealed.includes(1)} />
          )}
        </div>

        <div className="ranking-second-slot">
          {second && (
            <TopPlayer player={second} position={2} revealed={revealed.includes(2)} />
          )}
        </div>

        <div className="ranking-third-slot">
          {third && (
            <TopPlayer player={third} position={3} revealed={revealed.includes(3)} />
          )}
        </div>
      </section>

      <section className="ranking-lower-content">
        <section
          className={`ranking-achievements ${
            revealed.includes(1) ? "ranking-achievements--revealed" : ""
          }`}
        >
          {achievements.map((achievement) => (
            <AchievementCard
              key={achievement.title}
              title={achievement.title}
              player={achievement.alias}
              value={`${achievement.value} ${achievement.description}`}
              icon={getAchievementIcon(achievement.title)}
            />
          ))}
        </section>

        <section
          className={`ranking-rest ${revealed.includes(4) ? "ranking-rest--revealed" : ""}`}
          aria-label="Resto de jugadores"
        >
          {rest.length > 0 ? (
            rest.map((player, index) => (
              <div key={player.alias} className={`ranking-rest-row ${player.leftGame ? "ranking-rest-row--left" : ""}`}>
                <span className="ranking-rest-position">{index + 4}.</span>
                <span className="ranking-rest-name">
                  {player.alias}
                  {player.leftGame && <span className="leave-game-badge">leave_game</span>}
                </span>
                <span className="ranking-rest-score">{player.accumulatedScore} pts</span>
              </div>
            ))
          ) : (
            <div className="ranking-rest-empty">
              No hay más jugadores
            </div>
          )}
        </section>

      </section>
            <button
              type="button"
              className="ranking-home-button"
              onClick={async () => {
                await finishGame(numericGameId);
                navigate("/home", { replace: true });
              }}
            >
              Volver al inicio
            </button>
          </main>
        );
}

type TopPlayerProps = {
  readonly player: RoundScoreDTO;
  readonly position: 1 | 2 | 3;
  readonly revealed: boolean;
};

function TopPlayer({ player, position, revealed }: TopPlayerProps) {
  return (
    <article className={`top-player top-player--${position} ${revealed ? "top-player--revealed" : ""} ${player.leftGame ? "top-player--left" : ""}`}>
      <div className="top-player-avatar">
        {position === 1 && <span className="winner-crown">♛</span>}
        <span className="top-player-position">{position}</span>
      </div>

      <div className="top-player-info">
        <span className="top-player-name">
          {player.alias}
          {player.leftGame && <span className="leave-game-badge">leave_game</span>}
        </span>
        <span className="top-player-score">{player.accumulatedScore} pts</span>
      </div>
    </article>
  );
}

type AchievementCardProps = {
  readonly icon: string;
  readonly title: string;
  readonly player: string;
  readonly value: string;
};

function getAchievementIcon(title: string): string {
  if (title === "Maestro de bazas") return "⚔";
  if (title === "Mayor botín") return "💰";
  if (title === "Rey del desastre") return "☠";
  return "✦";
}

function AchievementCard({ icon, title, player, value }: AchievementCardProps) {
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

async function loadRankingWithRetry(gameId: number) {
  const MAX_ATTEMPTS = 5;
  const RETRY_DELAY_MS = 400;

  for (let attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
    const data = await getFinalRanking(gameId);

    const hasRanking =
      Array.isArray(data.finalScores) && data.finalScores.length > 0;

    if (hasRanking) {
      return data;
    }

    if (attempt < MAX_ATTEMPTS) {
      await new Promise((resolve) => globalThis.setTimeout(resolve, RETRY_DELAY_MS));
    }
  }

  return getFinalRanking(gameId);
}