import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { PATHS } from "../routes/paths";
import { useAuth } from "../auth/useAuth";
import { Modal } from "../components/Modal";
import { SoundSettings } from "../components/SoundSettings";
import { LogoutIcon } from "../assets/LogoutIcon";
import { SettingsIcon } from "../assets/SettingsIcon";
import { createGame } from "../services/games";
import { getActiveLobby, getLobby } from "../services/lobby";
import { useSoundEffect } from "../hooks/useSoundEffect";
import { SFX, SFX_VOLUME } from "../constants/sounds";
import "../styles/home.css";
import "../styles/sound-settings.css";

export default function Home() {
  const nav = useNavigate();
  const { user, logout } = useAuth();
  
  const [showLogoutModal, setShowLogoutModal] = useState(false);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [showSoundSettings, setShowSoundSettings] = useState(false);
  const [esPrivada, setEsPrivada] = useState(false);
  const [scoringMethod, setScoringMethod] = useState<string>("CLASSIC");
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [maxJugadores, setMaxJugadores] = useState(3);
  const [numRondas, setNumRondas] = useState(10);
  const [creating, setCreating] = useState(false);
  const [activeGame, setActiveGame] = useState<{ id: number; estado: string } | null>(null);

  const { play: playCreateGame } = useSoundEffect({
    src: SFX.CREATE_GAME,
    volume: SFX_VOLUME.CREATE_GAME,
  });
  const { play: playProfileView } = useSoundEffect({
    src: SFX.VIEW_PROFILE,
    volume: SFX_VOLUME.VIEW_PROFILE,
  });

  useEffect(() => {
    let cancelled = false;
    getActiveLobby()
      .then(({ id }) => getLobby(id))
      .then((lobby) => {
        if (!cancelled && (lobby.estado === "LOBBY" || lobby.estado === "EN_CURSO")) {
          setActiveGame({ id: lobby.id, estado: lobby.estado });
        }
      })
      .catch(() => {});
    return () => { cancelled = true; };
  }, []);

  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") setShowSoundSettings(false);
    };
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, []);

  const handleLogout = () => {
    void Promise.resolve(logout()).then(() => {
      nav(PATHS.LOGIN, { replace: true });
    });
  };

  const handleCreateGame = async () => {
      setCreating(true);
      try {
          playCreateGame();
          const response = await createGame({
              maxJugadores: maxJugadores,
              numRondas: numRondas,
              esPrivada: esPrivada,
              scoringMethod: scoringMethod,
          });
          
          setShowCreateModal(false);
          nav(getLobbyPath(response.id), { replace: true });
      } catch (error: unknown) {
          console.error("Error creando partida:", error);
          setShowCreateModal(false);
          const err = error as { status?: number };

          if (err.status === 409) {
            setErrorMessage(
              "Parece que ya estabas en una sala. Vuelve a entrar desde el listado de partidas o refresca."
            );
            return;
          }

          setErrorMessage("No se pudo crear la sala. Inténtalo de nuevo.");
          
      } finally {
          setCreating(false);
      }
  };

  return (
    <>
      {activeGame && (
        <div className="active-game-banner">
          <span>
            {activeGame.estado === "LOBBY"
              ? "Tienes una sala de espera activa"
              : "Tienes una partida en curso"}
          </span>
          <button
            className="banner-return-btn"
            onClick={() => nav(
              (activeGame.estado === "LOBBY"
                ? PATHS.LOBBY
                : PATHS.GAME
              ).replace(":gameId", String(activeGame.id)),
              { replace: true }
            )}
          >
            {activeGame.estado === "LOBBY" ? "Volver a la sala" : "Reconectar"}
          </button>
        </div>
      )}
    <button
      className={`settings-toggle-btn${activeGame ? ' with-banner' : ''}`}
      onClick={() => setShowSoundSettings(prev => !prev)}
      title="Ajustes de sonido"
      aria-label="Ajustes de sonido"
    >
      <SettingsIcon />
    </button>

    {showSoundSettings && (
      <div className={`sound-settings-overlay${activeGame ? ' with-banner' : ''}`}>
        <div
          className="sound-settings-backdrop"
          onClick={() => setShowSoundSettings(false)}
        />
        <SoundSettings />
      </div>
    )}

    <div className="home-container">
      <Modal
        isOpen={!!errorMessage} 
        title="¡Maldición!" 
        variant="danger"    
        confirmText="Entendido"
        cancelText=""       
        onConfirm={() => setErrorMessage(null)}
        onCancel={() => setErrorMessage(null)}
      >
        <p style={{ color: '#ffaaaa' }}>
            {errorMessage}
        </p>
      </Modal>

      <Modal
        isOpen={showLogoutModal}
        title="¿Abandonar la Taberna?"
        variant="standard"
        confirmText="Salir"
        cancelText="Quedarse"
        onConfirm={handleLogout}
        onCancel={() => setShowLogoutModal(false)}
      >
        <p>
            ¿Estás seguro de que quieres cerrar tu sesión?
            <br/><br/>
            Tendrás que volver a identificarte para entrar en el Gremio.
        </p>
      </Modal>

      <Modal
        isOpen={showCreateModal}
        title="Organizar Golpe"
        variant="standard"
        confirmText={creating ? "Creando..." : "Crear Sala"}
        cancelText="Cancelar"
        onConfirm={handleCreateGame}
        onCancel={() => setShowCreateModal(false)}
      >
        <div className="game-creation-form">
            <p style={{color: '#8f8f9d', fontSize: '0.9rem', marginBottom: '1.5rem', textAlign: 'center'}}>
                Establece las normas y sigue adelante.
            </p>

            <fieldset className="game-form-group compact-game-settings">
                <legend className="game-form-label">Configuración de la Partida</legend>

                <div className="compact-setting-row">
                    <label className="compact-setting">
                        <span>Miembros</span>
                        <select
                            value={maxJugadores}
                            onChange={(e) => setMaxJugadores(Number(e.target.value))}
                        >
                            {[3, 4, 5, 6, 7].map(num => (
                                <option key={num} value={num}>
                                    {num} jugadores
                                </option>
                            ))}
                        </select>
                    </label>

                    <label className="compact-setting">
                        <span>Rondas</span>
                        <select
                            value={numRondas}
                            onChange={(e) => setNumRondas(Number(e.target.value))}
                        >
                            {[1, 2, 3, 4, 5, 6, 7, 8, 9, 10].map(num => (
                                <option key={num} value={num}>
                                    {num} {num === 1 ? "ronda" : "rondas"}
                                </option>
                            ))}
                        </select>
                    </label>
                </div>
            </fieldset>

            <fieldset className="game-form-group">
                <legend className="game-form-label">Modo de Puntuación</legend>
                <div className="game-type-selector">
                    <button 
                        className={`type-btn ${scoringMethod === "CLASSIC" ? 'selected' : ''}`}
                        onClick={() => setScoringMethod("CLASSIC")}
                        type="button"
                    >
                        Clásico
                    </button>
                    <button 
                        className={`type-btn ${scoringMethod === "THIEF_COUNT" ? 'selected' : ''}`}
                        onClick={() => setScoringMethod("THIEF_COUNT")}
                        type="button"
                    >
                        Recuento del ladrón
                    </button>
                </div>
            </fieldset>

            <div className="game-type-selector">
                <button 
                    className={`type-btn ${esPrivada ? '' : 'selected'}`}
                    onClick={() => setEsPrivada(false)}
                    type="button"
                >
                    Pública
                </button>
                <button 
                    className={`type-btn ${esPrivada ? 'selected' : ''}`}
                    onClick={() => setEsPrivada(true)}
                    type="button"
                >
                    Privada
                </button>
            </div>

            <p className="game-mode-hint">
                {esPrivada 
                    ? "Solo visible para quien tenga la clave." 
                    : "Visible para todos los miembros del gremio."}
            </p>
        </div>
      </Modal>

      <div className="home-title-container">
        <h1 className="home-title">Thief King</h1>
      </div>

      <div className="action-bar">
        <button
          className="profile-badge"
          type="button"
          onClick={() => { playProfileView(); nav(PATHS.PROFILE); }}
        >
            <div className="profile-avatar-placeholder">
                {user?.alias ? user.alias.charAt(0).toUpperCase() : "?"}
            </div>
            <div className="profile-info">
                <span className="profile-label">Ladrón Activo</span>
                <span className="profile-alias">{user?.alias || "Desconocido"}</span>
            </div>
        </button>

        <div className="main-actions">
            <button 
                className="action-btn primary"
                onClick={() => nav(PATHS.GAMES)}
            >
                Buscar partida
            </button>
            <button 
                className="action-btn"
                onClick={() => setShowCreateModal(true)}
            >
                Crear Sala
            </button>
        </div>

        <div className="logout-section">
            <button 
                className="logout-btn" 
                onClick={() => setShowLogoutModal(true)}
                title="Cerrar Sesión"
            >
                <LogoutIcon />
                <span className="logout-text">Salir</span>
            </button>
        </div>
      </div>
    </div>
    </>  
  );
}

function getLobbyPath(id: number){
    return PATHS.LOBBY.replace(':gameId', String(id));
}

