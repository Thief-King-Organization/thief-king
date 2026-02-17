import { useParams, useNavigate } from "react-router-dom";
import { useState, useEffect } from "react";
import { useLobby } from "../../hooks/useLobby";
import { useAuth } from "../../auth/useAuth";
import { Modal } from "../../components/Modal";
import { PATHS } from "../../routes/paths";
import "../../styles/lobby.css";

export default function Lobby() {
    const { gameId } = useParams<{ gameId: string }>();
    const nav = useNavigate();
    const { user } = useAuth();

    const id = Number(gameId);
    const { lobby, loading, leaving, error, kicked, leave } = useLobby(id);

    const [showLeaveModal, setShowLeaveModal] = useState(false);

    const isHost = user?.alias === lobby?.anfitrion;

    // Navigate away when kicked (WebSocket disconnect or game removed)
    useEffect(() => {
        if (kicked) nav(PATHS.HOME, { replace: true });
    }, [kicked, nav]);

    const handleLeave = async () => {
        const ok = await leave();
        if (ok) nav(PATHS.HOME, { replace: true });
    };

    if (loading) {
        return (
            <div className="lobby-container">
                <div className="lobby-loading">
                    <div className="lobby-spinner" />
                    <p>Entrando a la sala...</p>
                </div>
            </div>
        );
    }

    if (error && !lobby) {
        return (
            <div className="lobby-container">
                <div className="lobby-error">
                    <p>{error}</p>
                    <button className="lobby-btn secondary" onClick={() => nav(PATHS.HOME)}>
                        Volver al Gremio
                    </button>
                </div>
            </div>
        );
    }

    if (!lobby) return null;

    const emptySlots = lobby.maxJugadores - lobby.jugadores.length;

    return (
        <div className="lobby-container">
            <Modal
                isOpen={showLeaveModal}
                title="¿Abandonar la Sala?"
                variant="danger"
                confirmText={leaving ? "Saliendo..." : "Abandonar"}
                cancelText="Quedarse"
                onConfirm={handleLeave}
                onCancel={() => setShowLeaveModal(false)}
            >
                <p>
                    Si abandonas la sala, perderás tu sitio.
                    {isHost && (
                        <>
                            <br /><br />
                            <strong style={{color: 'var(--tk-gold-muted)'}}>
                                Como anfitrión, el rol pasará a otro jugador.
                            </strong>
                        </>
                    )}
                </p>
            </Modal>

            <div className="lobby-shell">
                {/* HEADER */}
                <header className="lobby-header">
                    <div className="lobby-title-wrap">
                        <h1 className="lobby-title">Sala #{lobby.id}</h1>
                        <span className="lobby-status-badge">
                            <span className="dot live" />{" "}
                            EN ESPERA
                        </span>
                    </div>

                    {lobby.esPrivada && lobby.codigo && (
                        <div className="lobby-code-section">
                            <span className="code-label">Código de Invitación</span>
                            <div className="code-display">
                                <span className="code-value">{lobby.codigo}</span>
                                <button
                                    className="code-copy-btn"
                                    onClick={() => navigator.clipboard.writeText(lobby.codigo!)}
                                    title="Copiar código"
                                >
                                    📋
                                </button>
                            </div>
                        </div>
                    )}
                </header>

                {/* HOST INFO */}
                <div className="lobby-host-bar">
                    <span className="host-label">👑 Anfitrión:</span>
                    <span className="host-name">{lobby.anfitrion}</span>
                    <span className="lobby-capacity">
                        {lobby.jugadores.length} / {lobby.maxJugadores} ladrones
                    </span>
                </div>

                {/* ERROR BANNER */}
                {error && (
                    <div className="lobby-error-banner">
                        {error}
                    </div>
                )}

                {/* PLAYER GRID */}
                <section className="lobby-players">
                    <h2 className="players-title">La Banda</h2>
                    <div className="players-grid">
                        {lobby.jugadores.map((p) => (
                            <div
                                key={p.alias}
                                className={`player-card ${p.esAnfitrion ? "host" : ""} ${p.alias === user?.alias ? "self" : ""}`}
                            >
                                <div className="player-avatar">
                                    {p.alias.charAt(0).toUpperCase()}
                                </div>
                                <span className="player-name">{p.alias}</span>
                                {p.esAnfitrion && <span className="player-role">👑</span>}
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

                {/* ACTIONS */}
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
                            disabled={lobby.jugadores.length < 2}
                            title={lobby.jugadores.length < 2 ? "Se necesitan al menos 2 jugadores" : ""}
                        >
                            {lobby.jugadores.length < 2 ? "Esperando jugadores..." : "Iniciar Partida"}
                        </button>
                    )}
                </footer>
            </div>
        </div>
    );
}