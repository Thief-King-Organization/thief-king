import React from 'react';
import { useNavigate } from 'react-router-dom';
import { PATHS } from '../../routes/paths';
import { useProfile } from '../../hooks/useProfile';
import {
    ProfileHeaderInfo,
    ProfileViewMode,
    ProfileEditMode,
    ProfilePassMode,
    ProfileSummaryPanel,
    PasswordRulesPanel
} from './ProfileParts';
import '../../styles/profile.css';
import { Modal } from '../../components/Modal';

const Profile: React.FC = () => {
    const navigate = useNavigate();

    const {
        user, mode, setMode, loading, msg, fieldErrors,
        profileForm, setProfileForm, passForm, setPassForm,
        handleUpdate,
        handleChangePass,
        showEmailWarning,
        setShowEmailWarning,
        handleDeleteAccount,
        showDeleteWarning,
        setShowDeleteWarning,
        executeUpdate,
        hasChanges
    } = useProfile();

    return (
        <div className="profile-screen">
            <Modal
                isOpen={showEmailWarning}
                title="¡Alto ahí!"
                variant="danger"
                confirmText="Sí, cambiar y salir"
                cancelText="Mejor me quedo"
                onConfirm={executeUpdate}
                onCancel={() => setShowEmailWarning(false)}
            >
                <p>
                    Cambiar tu correo electrónico es un asunto serio en el Gremio.
                    <br /><br />
                    <strong>Tu sesión se cerrará inmediatamente</strong> para verificar tu nueva identidad.
                    <br /><br />
                    ¿Deseas continuar?
                </p>
            </Modal>

            <Modal
                isOpen={showDeleteWarning}
                title="¡Última advertencia!"
                variant="danger"
                confirmText="Sí, eliminar mi cuenta"
                cancelText="Mejor me quedo"
                onConfirm={handleDeleteAccount}
                onCancel={() => setShowDeleteWarning(false)}
            >
                <p>
                    Esta acción es <strong>irreversible</strong>.
                    <br /><br />
                    Tu ficha será destruida y perderás acceso para siempre.
                    <br /><br />
                    ¿Deseas continuar?
                </p>
            </Modal>

            <button className="back-btn" onClick={() => navigate(PATHS.HOME)}>
                ← VOLVER A LA GUARIDA
            </button>

            <div className="guild-sheet-container">
                <header className="guild-header">
                    <span className="guild-kicker">Archivo personal</span>
                    <h1 className="pirata-title">Ficha del Gremio</h1>
                    <div className="divider-gold" />
                </header>

                <main className="guild-body">
                    {msg && (
                        <div className={`status-msg ${msg.type} ${msg.hide ? 'hide' : ''}`}>
                            {msg.text}
                        </div>
                    )}

                    <section className="guild-hero-layout">
                        <ProfileHeaderInfo alias={user?.alias} mode={mode} />
                    </section>

                    <div className="guild-content-grid">
                        <section className="guild-main-panel">
                            {mode === 'VIEW' && <ProfileViewMode user={user} />}

                            {mode === 'EDIT' && (
                                <ProfileEditMode
                                    form={profileForm}
                                    setForm={setProfileForm}
                                    errors={fieldErrors}
                                />
                            )}

                            {mode === 'PASSWORD' && (
                                <ProfilePassMode
                                    form={passForm}
                                    setForm={setPassForm}
                                    errors={fieldErrors}
                                />
                            )}
                        </section>

                        {mode === 'VIEW' && (
                            <ProfileSummaryPanel
                                onHistory={() => navigate(PATHS.HISTORY)}
                                onStats={() => navigate(PATHS.STATS)}
                            />
                        )}

                        {mode === 'PASSWORD' && <PasswordRulesPanel />}
                    </div>
                </main>

                <footer className="guild-footer">
                    {mode === 'VIEW' ? (
                        <>
                            <button className="action-btn-small" onClick={() => setMode('EDIT')}>
                                ✎ Editar datos
                            </button>

                            <button className="action-btn-small secondary" onClick={() => setMode('PASSWORD')}>
                                🛡 Seguridad
                            </button>

                            <button
                                className="action-btn-danger"
                                onClick={() => setShowDeleteWarning(true)}
                            >
                                ☠ Eliminar cuenta
                            </button>
                        </>
                    ) : (
                        <>
                            <button
                                className="action-btn-small confirm"
                                onClick={mode === 'EDIT' ? handleUpdate : handleChangePass}
                                disabled={loading || !hasChanges}
                            >
                                {loading ? 'Guardando...' : 'Confirmar cambios'}
                            </button>

                            <button className="action-btn-small cancel" onClick={() => setMode('VIEW')}>
                                Cancelar
                            </button>
                        </>
                    )}
                </footer>
            </div>
        </div>
    );
};

export default Profile;