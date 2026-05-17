import { useEffect, useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { getFinalRanking, type RoundScoreDTO } from "../../services/game";
import "../../styles/game-ranking.css";

const PODIUM_REVEAL_DELAY = 900;

export default function GameRanking() {
  const { gameId } = useParams();
  const numericGameId = Number(gameId);
  const navigate = useNavigate();

  const [ranking, setRanking] = useState<RoundScoreDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [revealedPlaces, setRevealedPlaces] = useState<number[]>([]);

  useEffect(() => {
    async function loadRanking() {
      try {
        const data = await getFinalRanking(numericGameId);
        setRanking(data.finalScores);
      } finally {
        setLoading(false);
      }
    }

    void loadRanking();
  }, [numericGameId]);

  const podiumPlayers = useMemo(() => ranking.slice(0, 3), [ranking]);
  const otherPlayers = useMemo(() => ranking.slice(3), [ranking]);

  useEffect(() => {
    if (podiumPlayers.length === 0) {
      return;
    }

    const revealOrder = [3, 2, 1].filter((place) => place <= podiumPlayers.length);
    const timers = revealOrder.map((place, index) =>
      window.setTimeout(() => {
        setRevealedPlaces((current) => [...current, place]);
      }, index * PODIUM_REVEAL_DELAY)
    );

    return () => {
      timers.forEach(window.clearTimeout);
    };
  }, [podiumPlayers.length]);

  if (loading) {
    return (
      <main className="ranking-page">
        <div className="ranking-loading">Preparando el ranking final...</div>
      </main>
    );
  }

  return (
    <main className="ranking-page">
      <section className="ranking-hero">
        <span className="ranking-kicker">Partida finalizada</span>
        <h1>Ranking final</h1>
        <p>La tripulación ya ha contado el botín. Este es el resultado final.</p>
      </section>

      <section className="podium-section" aria-label="Podio final">
        {podiumPlayers[1] && (
          <PodiumCard
            player={podiumPlayers[1]}
            place={2}
            revealed={revealedPlaces.includes(2)}
          />
        )}

        {podiumPlayers[0] && (
          <PodiumCard
            player={podiumPlayers[0]}
            place={1}
            revealed={revealedPlaces.includes(1)}
          />
        )}

        {podiumPlayers[2] && (
          <PodiumCard
            player={podiumPlayers[2]}
            place={3}
            revealed={revealedPlaces.includes(3)}
          />
        )}
      </section>

      {otherPlayers.length > 0 && (
        <section className="ranking-list-section">
          <h2>Resto de participantes</h2>

          <ol className="ranking-list" start={4}>
            {otherPlayers.map((player, index) => (
              <li key={player.alias} className="ranking-list-item">
                <span className="ranking-list-position">#{index + 4}</span>
                <span className="ranking-list-name">{player.alias}</span>
                <span className="ranking-list-score">{player.accumulatedScore} pts</span>
              </li>
            ))}
          </ol>
        </section>
      )}

      <div className="ranking-actions">
        <button
          type="button"
          className="ranking-action-button"
          onClick={() => navigate("/home")}
        >
          Volver al inicio
        </button>
      </div>
    </main>
  );
}

type PodiumCardProps = {
  player: RoundScoreDTO;
  place: 1 | 2 | 3;
  revealed: boolean;
};

function PodiumCard({ player, place, revealed }: PodiumCardProps) {
  return (
    <article className={`podium-card podium-card--${place} ${revealed ? "podium-card--revealed" : ""}`}>
      <div className="podium-medal">{place}</div>

      <div className="podium-player">
        <span className="podium-player-name">{player.alias}</span>
        <span className="podium-player-score">{player.accumulatedScore} pts</span>
      </div>

      <div className="podium-details">
        <span>Apuesta: {player.bet}</span>
        <span>Bazas: {player.wonTricks}</span>
        <span>Última ronda: {player.roundTotalPoints} pts</span>
      </div>
    </article>
  );
}