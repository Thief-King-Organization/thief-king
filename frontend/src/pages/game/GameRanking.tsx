import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { getFinalRanking, type RoundScoreDTO } from "../../services/game";
import "../../styles/game-ranking.css";

const REVEAL_DELAY = 900;

export default function GameRanking() {
  const { gameId } = useParams();
  const numericGameId = Number(gameId);
  const navigate = useNavigate();

  const [ranking, setRanking] = useState<RoundScoreDTO[]>([]);
  const [loading, setLoading] = useState(true);
  const [revealed, setRevealed] = useState<number[]>([]);

  // 1. Carga de datos (Solo un useEffect para esto)
  useEffect(() => {
    async function loadRanking() {
      try {
        const data = await getFinalRanking(numericGameId);
        console.log("Ranking final recibido:", data);
        setRanking(data.finalScores);
      } catch (error) {
        console.error("Error cargando ranking final:", error);
      } finally {
        setLoading(false);
      }
    }
    void loadRanking();
  }, [numericGameId]);

  // 2. Animación de revelado
  useEffect(() => {
    if (ranking.length === 0) return;

    const order = [3, 2, 1, 4];
    const timers = order.map((place, index) =>
      window.setTimeout(() => {
        setRevealed((current) => [...current, place]);
      }, index * REVEAL_DELAY)
    );

    return () => timers.forEach(window.clearTimeout);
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
    <main className="ranking-page">
      <h1 className="ranking-title">Top de ladrones</h1>

      {safeRanking.length === 0 && (
        <p className="ranking-empty">
          No se han recibido datos del ranking final.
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

      {rest.length > 0 && (
        <section
          className={`ranking-rest ${revealed.includes(4) ? "ranking-rest--revealed" : ""}`}
          aria-label="Resto de jugadores"
        >
          {rest.map((player, index) => (
            <div key={player.alias} className="ranking-rest-row">
              <span className="ranking-rest-position">{index + 4}.</span>
              <span className="ranking-rest-name">{player.alias}</span>
              <span className="ranking-rest-score">{player.accumulatedScore} pts</span>
            </div>
          ))}
        </section>
      )}

      <button
        type="button"
        className="ranking-home-button"
        onClick={() => navigate("/home", { replace: true })}
      >
        Volver al inicio
      </button>
    </main>
  );
}

type TopPlayerProps = {
  player: RoundScoreDTO;
  position: 1 | 2 | 3;
  revealed: boolean;
};

function TopPlayer({ player, position, revealed }: TopPlayerProps) {
  return (
    <article className={`top-player top-player--${position} ${revealed ? "top-player--revealed" : ""}`}>
      <div className="top-player-avatar">
        <span>{position}</span>
      </div>

      <div className="top-player-info">
        <span className="top-player-name">{player.alias}</span>
        <span className="top-player-score">{player.accumulatedScore} pts</span>
      </div>
    </article>
  );
}