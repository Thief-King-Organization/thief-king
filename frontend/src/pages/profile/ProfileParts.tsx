import React from "react";
import type {
    UpdateProfileRequest,
    ChangePasswordRequest,
    ProfileResponse,
} from "../../services/auth";
import type { ProfileMode } from "../../hooks/useProfile";

const RANK_LABELS: Record<ProfileMode, string> = {
    VIEW: "Ladrón Novato",
    EDIT: "Modificando Registro",
    PASSWORD: "Protocolo de Seguridad",
};

interface HeaderProps {
    alias?: string;
    mode: ProfileMode;
}

export const ProfileHeaderInfo: React.FC<HeaderProps> = ({ alias, mode }) => (
    <section className="profile-hero">
        <div className="profile-avatar-area">
            <div className="avatar-glow" />

            <div className="avatar-frame">
                <span className="avatar-letter">{alias?.[0] || "T"}</span>
            </div>
        </div>

        <div className="profile-identity">
            <span className="profile-identity-kicker">Miembro del gremio</span>
            <h2 className="alias-display">{alias}</h2>
            <span className="rank-label">{RANK_LABELS[mode]}</span>
        </div>
    </section>
);

interface ViewProps {
    user: ProfileResponse | null;
}

export const ProfileViewMode: React.FC<ViewProps> = ({ user }) => (
    <section className="info-parchment">
        <span className="guild-panel-title">Datos personales</span>

        <div className="info-field">
            <span>Nombre Real</span>
            <p>
                {user?.nombre} {user?.apellidos}
            </p>
        </div>

        <div className="info-field">
            <span>Contacto (Email)</span>
            <p>{user?.email}</p>
        </div>
    </section>
);

interface ProfileSummaryProps {
    onHistory: () => void;
    onStats: () => void;
}

export const ProfileSummaryPanel: React.FC<ProfileSummaryProps> = ({
    onHistory,
    onStats,
}) => (
    <aside className="guild-summary-panel">
        <span className="guild-panel-title">Actividad del gremio</span>

        <div className="guild-summary-grid">
            <button type="button" className="guild-summary-card" onClick={onHistory}>
                <span className="guild-summary-icon">📜</span>

                <div>
                    <strong>Historial</strong>
                    <small>Consulta tus golpes anteriores</small>
                </div>

                <span className="guild-summary-arrow">›</span>
            </button>

            <button type="button" className="guild-summary-card" onClick={onStats}>
                <span className="guild-summary-icon">♛</span>

                <div>
                    <strong>Estadísticas</strong>
                    <small>Revisa tu progreso y logros</small>
                </div>

                <span className="guild-summary-arrow">›</span>
            </button>
        </div>
    </aside>
);

interface EditProps {
    form: UpdateProfileRequest;
    setForm: (f: UpdateProfileRequest) => void;
    errors: Record<string, string>;
}

export const ProfileEditMode: React.FC<EditProps> = ({
    form,
    setForm,
    errors,
}) => (
    <section className="info-parchment editable">
        <span className="guild-panel-title">Modificar ficha</span>

        <div className="info-field">
            <span>Alias (Cifrado)</span>
            <input
                className="guild-input"
                value={form.alias}
                onChange={(e) => setForm({ ...form, alias: e.target.value })}
            />
            {errors.alias && <span className="error-text">{errors.alias}</span>}
        </div>

        <div className="info-field">
            <span>Nombre</span>
            <input
                className="guild-input"
                value={form.nombre}
                onChange={(e) => setForm({ ...form, nombre: e.target.value })}
            />
            {errors.nombre && <span className="error-text">{errors.nombre}</span>}
        </div>

        <div className="info-field">
            <span>Apellidos</span>
            <input
                className="guild-input"
                value={form.apellidos}
                onChange={(e) => setForm({ ...form, apellidos: e.target.value })}
            />
        </div>

        <div className="info-field">
            <span>Email</span>
            <input
                className="guild-input"
                value={form.email}
                onChange={(e) => setForm({ ...form, email: e.target.value })}
            />
            {errors.email && <span className="error-text">{errors.email}</span>}
        </div>
    </section>
);

interface PassProps {
    form: ChangePasswordRequest;
    setForm: (f: ChangePasswordRequest) => void;
    errors: Record<string, string>;
}

export const ProfilePassMode: React.FC<PassProps> = ({
    form,
    setForm,
    errors,
}) => {
    const [showPasswords, setShowPasswords] = React.useState(false);
    const passwordType = showPasswords ? "text" : "password";

    return (
        <section className="info-parchment editable">
            <span className="guild-panel-title">Seguridad</span>

            <div className="info-field">
                <span>Clave Actual</span>
                <input
                    type={passwordType}
                    className="guild-input"
                    value={form.oldPassword}
                    onChange={(e) =>
                        setForm({ ...form, oldPassword: e.target.value })
                    }
                />
            </div>

            <div className="info-field">
                <span>Nueva Clave</span>
                <input
                    type={passwordType}
                    className="guild-input"
                    value={form.newPassword}
                    onChange={(e) =>
                        setForm({ ...form, newPassword: e.target.value })
                    }
                />
                {errors.newPassword && (
                    <span className="error-text">{errors.newPassword}</span>
                )}
            </div>

            <div className="info-field">
                <span>Confirmar</span>
                <input
                    type={passwordType}
                    className="guild-input"
                    value={form.confirmPassword}
                    onChange={(e) =>
                        setForm({ ...form, confirmPassword: e.target.value })
                    }
                />
            </div>

            <button
                type="button"
                className="show-password-toggle"
                onClick={() => setShowPasswords((current) => !current)}
            >
                {showPasswords ? "Ocultar claves" : "Mostrar claves"}
            </button>
        </section>
    );
};

export const PasswordRulesPanel: React.FC = () => (
    <aside className="guild-summary-panel">
        <span className="guild-panel-title">Recuerda</span>

        <div className="password-rules-content">
            <p>
                Para proteger tu ficha del gremio, la nueva clave debe cumplir
                estas condiciones:
            </p>

            <ul>
                <li>Mínimo 8 caracteres.</li>
                <li>Al menos una letra minúscula.</li>
                <li>Al menos una letra mayúscula.</li>
                <li>Al menos un número.</li>
                <li>Al menos un carácter especial.</li>
            </ul>
        </div>
    </aside>
);