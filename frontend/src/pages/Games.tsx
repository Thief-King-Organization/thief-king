import { useMemo } from "react";
import { useNavigate } from "react-router-dom";
import { PATHS } from "../routes/paths";
import { usePublicGames } from "../hooks/usePublicGames";
import "../styles/games.css";

export default function Games() {
  const nav = useNavigate();
  const { games, status, wsConnected } = usePublicGames();

  const statusLabel = useMemo(() => {
    if (status === "idle") return { text: "Conectando...", tone: "standard" };
    if (status === "loading") return { text: "Buscando...", tone: "standard" };
    if (status === "error") return { text: "Error de Red", tone: "danger" };

    return wsConnected
      ? { text: "En línea", tone: "success" }
      : { text: "Desconectado", tone: "danger" };
  }, [status, wsConnected]);

  /* const handleJoin = (gameId: number) => {
      nav(`/lobby/${gameId}`);
  }; */

  return (
    <div className="games-container">
      <div className="games-shell">

        <header className="games-header">
          <button className="games-back" type="button" onClick={() => nav(PATHS.HOME)}>
            <span>←</span> Volver
          </button>

          <div className="games-title-wrap">
            <h1 className="games-title">Tablón de Golpes</h1>
            <div className="games-subtitle">Partidas Públicas Disponibles</div>
          </div>

          <div className={`games-badge ${statusLabel.tone}`}>
            <span className="dot" />
            {statusLabel.text}
          </div>
        </header>

        <main className="games-main">
            
            {games.length === 0 && status !== 'loading' ? (
              <div className="games-empty">
                <div className="games-empty-icon">🕯️</div>
                <div className="games-empty-title">El gremio está en silencio</div>
                <div className="games-empty-text">
                  No hay partidas públicas activas en este momento.
                  <br/>¿Por qué no organizas tú el próximo golpe?
                </div>

                <button
                  className="games-empty-cta"
                  type="button"
                  onClick={() => nav(PATHS.HOME)}
                >
                  Crear Nueva Sala
                </button>
              </div>
            ) : (

              <ul className="games-list">
                {games.map((g) => {
                  const percent = Math.min(100, Math.round((g.jugadoresActuales / g.maxJugadores) * 100));
                  const isFull = g.jugadoresActuales >= g.maxJugadores;

                  let barClass = "low";
                  if (percent > 50) barClass = "med";
                  if (percent > 85) barClass = "full";

                  return (
                    <li className={`game-item ${isFull ? 'full' : ''}`} key={g.id}>
                      
                      <div className="game-meta">
                        <div className="game-header-row">
                            <span className="game-id">Sala #{g.id}</span>
                        </div>

                        <div className="game-capacity">
                            <span className="capacity-text">
                                {g.jugadoresActuales} / {g.maxJugadores} Ladrones
                            </span>
                            <div className="capacity-bar-bg">
                                <div 
                                    className={`capacity-bar-fill ${barClass}`} 
                                    style={{ width: `${percent}%` }}
                                />
                            </div>
                        </div>
                      </div>

                      {/* Localización del botón para la funcionalidadC37 */}
                      {/* <button 
                        className="join-btn"
                        disabled={isFull}
                        onClick={() => handleJoin(g.id)}
                      >
                        {isFull ? "LLENA" : "UNIRSE"}
                      </button> */}

                    </li>
                  );
                })}
              </ul>
            )}
        </main>
      </div>
    </div>
  );
}