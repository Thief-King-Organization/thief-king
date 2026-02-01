import React from 'react';
import { useAuth } from '../auth/useAuth';
import { useNavigate } from 'react-router-dom';
import { PATHS } from '../routes/paths';
import '../profile.css';

const Profile: React.FC = () => {
    const { user } = useAuth();
    const navigate = useNavigate();

    return (
        <div className="profile-screen">
            <button className="back-btn" onClick={() => navigate(PATHS.HOME)}>
                ← VOLVER A LA GUARIDA
            </button>

            <div className="guild-sheet-container">
                <header className="guild-header">
                    <h1 className="pirata-title">Ficha del Gremio</h1>
                    <div className="divider-gold"></div>
                </header>

                <main className="guild-body">
                    {/* Avatar estilizado */}
                    <div className="avatar-section">
                        <div className="avatar-frame">
                            <span className="avatar-letter">{user?.alias?.[0] || 'T'}</span>
                        </div>
                        <h2 className="alias-display">{user?.alias}</h2>
                        <span className="rank-label">Ladrón Novato</span>
                    </div>

                    <div className="info-parchment">
                        <div className="info-field">
                            <span>Nombre Real</span>
                            <p>{user?.nombre} {user?.apellidos}</p>
                        </div>
                        <div className="info-field">
                            <span>Contacto (Email)</span>
                            <p>{user?.email}</p>
                        </div>
                    </div>
                </main>

                <footer className="guild-footer">
                    <button className="action-btn-small">Editar Datos</button>
                    <button className="action-btn-danger">Abandonar Gremio</button>
                </footer>
            </div>
        </div>
    );
};

export default Profile;