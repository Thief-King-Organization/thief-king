import { useState, useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { PATHS } from "../routes/paths";
import { useAuth } from "../auth/useAuth";
import { Modal } from "../components/Modal";
import { LogoutIcon } from "../assets/LogoutIcon";
import { createGame } from "../services/games";
import { getActiveLobby } from "../services/lobby";
import "../styles/home.css";

export default function Home() {
  const nav = useNavigate();
  const { user, logout } = useAuth();
  
  const [showLogoutModal, setShowLogoutModal] = useState(false);
  const [showCreateModal, setShowCreateModal] = useState(false);

  const [esPrivada, setEsPrivada] = useState(false);

  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const [maxJugadores, setMaxJugadores] = useState(4);
  const [creating, setCreating] = useState(false);
  const [activeGameId, setActiveGameId] = useState<number | null>(null);

  useEffect(() => {
    getActiveLobby()
      .then((res) => setActiveGameId(res.id))
      .catch(() => setActiveGameId(null));
  }, []);

  const handleLogout = () => {
    void Promise.resolve(logout()).then(() => {
      nav(PATHS.LOGIN, { replace: true });
    });
  };

  const handleCreateGame = async () => {
      setCreating(true);
      try {
          const response = await createGame({
              maxJugadores: maxJugadores,
              esPrivada: esPrivada 
          });
          
          setShowCreateModal(false);
          nav(getLobbyPath(response.id)); 
      } catch (error: unknown) {
          console.error("Error creando partida:", error);
          setShowCreateModal(false);

          const err = error as { status?: number };
          if (err.status === 409) {
              try {
                  const active = await getActiveLobby();
                  nav(getLobbyPath(active.id));
                  return;
              } catch {
                  // Fall through to generic error
              }
          }

          setErrorMessage("No se pudo crear la sala. Inténtalo de nuevo.");
          
      } finally {
          setCreating(false);
      }
  };

  return (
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

            <fieldset className="game-form-group">
                <legend className="game-form-label">Miembros de la Banda</legend>
                <div className="player-selector" id="player-selector">
                    {[3, 4, 5, 6, 7, 8].map(num => (
                        <button
                            key={num}
                            className={`player-count-btn ${maxJugadores === num ? 'selected' : ''}`}
                            onClick={() => setMaxJugadores(num)}
                            type="button"
                        >
                            {num}
                        </button>
                    ))}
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

      {activeGameId && (
        <div className="active-game-banner">
          <span>⚔️ Tienes una partida en curso</span>
          <button
            className="banner-return-btn"
            onClick={() => nav(getLobbyPath(activeGameId))}
          >
            Volver a la Sala
          </button>
        </div>
      )}

      <div className="home-title-container">
        <h1 className="home-title">Thief King</h1>
        <div className="home-subtitle">Shadows & Betrayal</div>
      </div>

      <div className="action-bar">
        <button
          className="profile-badge"
          type="button"
          onClick={() => nav(PATHS.PROFILE)}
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
  );
}

function getLobbyPath(id: number){
    return PATHS.LOBBY.replace(':gameId', String(id));
}

