import { useNavigate } from "react-router-dom";
import { PATHS } from "../routes/paths";
import { useAuth } from "../auth/useAuth";
import "../styles/home.css";

export default function Home() {
  const nav = useNavigate();
  const { user } = useAuth();


  return (
    <div className="home-container">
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
      </div>
    </div>
  );
}