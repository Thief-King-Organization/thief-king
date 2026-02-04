// src/pages/Home.tsx
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { PATHS } from "../routes/paths";
import { useAuth } from "../auth/useAuth";
import { Modal } from "../components/Modal";
import { LogoutIcon } from "../assets/LogoutIcon";
import "../styles/home.css";

export default function Home() {
  const nav = useNavigate();
  const { user, logout } = useAuth();
  const [showLogoutModal, setShowLogoutModal] = useState(false);

  const handleLogout = () => {
    logout();
    nav(PATHS.LOGIN, { replace: true });
  };

  return (
    <div className="home-container">
      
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
            <button className="action-btn primary">Buscar Partida</button>
            <button className="action-btn">Crear Sala</button>
        </div>

        <div className="logout-section">
            <button 
                className="logout-btn" 
                onClick={() => setShowLogoutModal(true)}
                title="Cerrar Sesión"
            >
                <LogoutIcon width={20} height={20} />
                <span className="logout-text">Salir</span>
            </button>
        </div>
      </div>
    </div>
  );
}