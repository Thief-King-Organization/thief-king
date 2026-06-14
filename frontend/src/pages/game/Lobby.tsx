import { useParams, useNavigate } from "react-router-dom";
import { useState, useEffect } from "react";
import { useLobby } from "../../hooks/useLobby";
import { useAuth } from "../../auth/useAuth";
import { Modal } from "../../components/Modal";
import { PATHS } from "../../routes/paths";
import { SCORING_LABEL } from "../../constants/scoring";
import "../../styles/lobby.css";

export default function Lobby() {
    const { gameId } = useParams<{ gameId: string }>();
    const nav = useNavigate();
    const { user } = useAuth();

    const id = Number(gameId);
    const { lobby, loading, leaving, error, kicked, gameStarted, leave, start } = useLobby(id);

    const [showLeaveModal, setShowLeaveModal] = useState(false);
    const [showStartModal, setShowStartModal] = useState(false);
    const [copied, setCopied] = useState(false);

    const isHost = user?.alias === lobby?.anfitrion;

    useEffect(() => {
        if (kicked) nav(PATHS.HOME, { replace: true });
    }, [kicked, nav]);

    useEffect(() => {
    if (gameStarted && gameId) {
        nav(PATHS.GAME.replace(":gameId", gameId), { replace: true });
      }
    }, [gameStarted, gameId, nav]);

    const handleLeave = async () => {
        const ok = await leave();
        if (ok) nav(PATHS.GAMES, { replace: true });
    };

    const handleStart = () => {
        if (lobby && lobby.jugadores.length < lobby.maxJugadores) {
            setShowStartModal(true);
        } else {
            start();
        }
    };

    const handleCopyCode = () => {
        if (lobby?.codigo) {
            navigator.clipboard.writeText(lobby.codigo);
            setCopied(true);
            setTimeout(() => setCopied(false), 2000);
        }
    };

    if (loading) {
        return (
            <div className="lobby-container">
                <div className="lobby-loading">
                    <div className="lobby-spinner" />
                    <p>Entrando a la guarida...</p>
                </div>
            </div>
        );
    }

    if (error || !lobby) {
        return (
            <div className="lobby-container">
                <div className="lobby-shell">
                    <div className="lobby-card" style={{ textAlign: "center" }}>
                        <h2 style={{ color: "var(--tk-red-alert)" }}>El golpe ha fallado</h2>
                        <p>{error || "No se ha podido encontrar la sala."}</p>
                        <button className="lobby-btn secondary" onClick={() => nav(PATHS.GAMES)}>
                            Volver al Gremio
                        </button>
                    </div>
                </div>
            </div>
        );
    }

    const emptySlots = Math.max(0, lobby.maxJugadores - lobby.jugadores.length);
    const fillPercent = (lobby.jugadores.length / lobby.maxJugadores) * 100;

    return (
        <div className="lobby-container">
            <Modal
                isOpen={showLeaveModal}
                title="¿Abandonar el golpe?"
                variant="danger"
                onConfirm={handleLeave}
                onCancel={() => setShowLeaveModal(false)}
                confirmText="Huir cobardemente"
                cancelText="Quedarme"
            >
                <p>Si sales ahora, los demás ladrones tendrán que buscar un reemplazo.</p>
            </Modal>

            <Modal
                isOpen={showStartModal}
                title="¿Iniciar sin sala completa?"
                variant="standard"
                onConfirm={() => { setShowStartModal(false); start(); }}
                onCancel={() => setShowStartModal(false)}
                confirmText="Iniciar igualmente"
                cancelText="Esperar"
            >
                <p>Aún quedan {lobby ? lobby.maxJugadores - lobby.jugadores.length : 0} hueco/s vacío/s. ¿Seguro que quieres iniciar el golpe?</p>
            </Modal>

            <div className="lobby-shell">
                <div className="lobby-card">
                    <header className="lobby-header">
                        <h1 className="lobby-title">Sala de Planificación</h1>
                        <div className="lobby-meta">
                            <span>Misión de  {lobby.anfitrion} {lobby.esPrivada ? "(Privada)" : "(Pública)"}</span>
                            <span className="lobby-mode-tag">
                                {SCORING_LABEL[lobby.scoringMethod ?? "CLASSIC"]}
                            </span>
                            
                            <div className="capacity-wrapper">
                                <span className="capacity-text">
                                    Ladrones: {lobby.jugadores.length} / {lobby.maxJugadores} - Rondas: {lobby.numRondas ?? 10}
                                </span>
                                <div className="capacity-bar-bg">
                                    <div 
                                        className="capacity-bar-fill" 
                                        style={{ width: `${fillPercent}%` }}
                                    />
                                </div>
                            </div>
                        </div>

                        {lobby.esPrivada && lobby.codigo && (
                            <div className="invite-code-section">
                                <span className="invite-code-label">Contraseña de acceso:</span>
                                <div className="invite-code-pill" title="Pasa el ratón para revelar">
                                    <span className="invite-code-text censored">
                                        {lobby.codigo}
                                    </span>
                                    <button className="copy-btn" onClick={handleCopyCode}>
                                        {copied ? "¡Copiado!" : "Copiar"}
                                    </button>
                                </div>
                            </div>
                        )}
                    </header>

                    <section className="lobby-players-section">
                        <div className="lobby-players">
                            {lobby.jugadores.map((p) => (
                                <div 
                                    key={p.alias} 
                                    className={`player-card ${p.esAnfitrion ? 'is-host' : ''}`}
                                >
                                    {p.esAnfitrion && <span className="host-badge" title="Jefe de la banda">LÍDER</span>}
                                    <div className="player-avatar">
                                        {p.alias.charAt(0).toUpperCase()}
                                    </div>
                                    <span className="player-name">
                                        {p.alias} {p.alias === user?.alias && "(Tú)"}
                                    </span>
                                </div>
                            ))}

                            {Array.from({ length: emptySlots }).map((_, i) => (
                                <div key={`empty-seat-${lobby.jugadores.length + i + 1}`} className="player-card empty">
                                    <div className="player-avatar empty-avatar">?</div>
                                    <span className="player-name empty-name">Esperando...</span>
                                </div>
                            ))}
                        </div>
                    </section>

                    <footer className="lobby-actions">
                        <button
                            className="lobby-btn danger"
                            onClick={() => setShowLeaveModal(true)}
                            disabled={leaving}
                        >
                            Abandonar Sala
                        </button>

                        {isHost && (
                            <button
                                className="lobby-btn primary"
                                disabled={lobby.jugadores.length < 3}
                                title={lobby.jugadores.length < 3 ? "Falta equipo para el golpe" : "Iniciar la partida"}
                                onClick={handleStart}
                            >
                                Iniciar Golpe
                            </button>
                        )}
                    </footer>
                </div>
            </div>
        </div>
    );
}

