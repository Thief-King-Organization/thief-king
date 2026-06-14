import { useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { PATHS } from "../routes/paths";
import { usePublicGames } from "../hooks/usePublicGames";
import { joinGame, joinGameByCode } from "../services/games";
import { SCORING_LABEL } from "../constants/scoring";
import "../styles/games.css";

export default function Games() {
  const nav = useNavigate();
  const { games, status, wsConnected } = usePublicGames();
  const [joiningId, setJoiningId] = useState<number | null>(null);
  const [privateCode, setPrivateCode] = useState("");
  const [joiningPrivate, setJoiningPrivate] = useState(false);
  const [privateError, setPrivateError] = useState<string | null>(null);

  const statusLabel = useMemo(() => {
    if (status === "idle") return { text: "Conectando...", tone: "standard" };
    if (status === "loading") return { text: "Buscando...", tone: "standard" };
    if (status === "error") return { text: "Error de Red", tone: "danger" };

    return wsConnected
      ? { text: "En línea", tone: "success" }
      : { text: "Desconectado", tone: "danger" };
  }, [status, wsConnected]);

  const handleJoin = async (gameId: number) => {
    setJoiningId(gameId);
    try {
      await joinGame(gameId);
      nav(`/lobby/${gameId}`, { replace: true });
    } catch {
      setJoiningId(null);
    }
  };

  const handleJoinPrivate = async (e?: React.FormEvent) => {
    e?.preventDefault();
    setPrivateError(null);

    const code = privateCode.trim().toUpperCase();
    if (!code) return;

    if (code.length !== 10) {
      setPrivateError("El código debe tener 10 caracteres.");
      return;
    }

    setJoiningPrivate(true);
    try {
      const { gameId } = await joinGameByCode(code);
      nav(`/lobby/${gameId}`, { replace: true });
    } catch {
      setPrivateError("No se pudo unir. Revisa el código.");
      setJoiningPrivate(false);
    }
  };

  return (
    <div className="games-container">
      <div className="games-shell">

        <header className="games-header">
          <button className="games-back" type="button" onClick={() => nav(PATHS.HOME)}>
            <span>←</span> Volver
          </button>

          <div className="games-title-wrap">
            <h1 className="games-title">Tablón de Golpes</h1>
          </div>

          <div className={`games-badge ${statusLabel.tone}`}>
            <span className="dot" />
            {statusLabel.text}
          </div>
        </header>

        <main className="games-main">
            
            <section className="games-private">
              <div className="games-private-card">
                
                <div className="games-private-info">
                  <div className="games-private-kicker">CÓDIGO DEL GOLPE</div>
                  <div className="games-private-hint">Introduce la contraseña para acceder a una sala privada.</div>
                </div>

                <div className="games-private-action-area">
                  <form id="join-private-form" className="games-private-form" onSubmit={handleJoinPrivate}>
                    <input
                      className="games-private-input"
                      value={privateCode}
                      onChange={(e) => setPrivateCode(e.target.value)}
                      placeholder="CÓDIGO..."
                      autoComplete="off"
                      maxLength={10} 
                    />
                    <button
                      className="games-private-cta"
                      type="submit"
                      disabled={privateCode.length !== 10 || joiningPrivate}
                    >
                      {joiningPrivate ? "UNIENDO..." : "UNIRSE"}
                    </button>
                  </form>
                  
                  {privateError && <div className="games-private-error">{privateError}</div>}
                </div>

              </div>
            </section>

            <div className="games-section-sep">
              <span className="games-section-sep-label">PARTIDAS PÚBLICAS</span>
            </div>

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

                  let buttonLabel = "UNIRSE";
                  if (joiningId === g.id) buttonLabel = "UNIENDO...";
                  else if (isFull) buttonLabel = "LLENA";

                  return (
                    <li className={`game-item ${isFull ? 'full' : ''}`} key={g.id}>
                      
                      <div className="game-meta">
                        <div className="game-header-row">
                            <span className="game-id">Sala de {g.anfitrion}</span>
                            <span className="game-mode-tag">
                              {SCORING_LABEL[g.scoringMethod ?? "CLASSIC"]}
                            </span>
                        </div>

                        <div className="game-capacity">
                            <span className="capacity-text">
                                {g.jugadoresActuales} / {g.maxJugadores} Ladrones - {g.numRondas ?? 10} Rondas
                            </span>
                            <div className="capacity-bar-bg">
                                <div 
                                    className={`capacity-bar-fill ${barClass}`} 
                                    style={{ width: `${percent}%` }}
                                />
                            </div>
                        </div>
                      </div>

                      <button 
                        className="join-btn"
                        disabled={isFull || joiningId === g.id}
                        onClick={() => handleJoin(g.id)}
                      >
                        {buttonLabel}
                      </button>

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