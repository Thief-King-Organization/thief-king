import { useNavigate } from "react-router-dom";
import { PATHS } from "../routes/paths";
import { useState, useEffect } from "react";
import { useAuth } from "../auth/useAuth.ts";
import AuthCardLayout from "../components/AuthCardLayout.tsx";
import { SettingsIcon } from "../assets/SettingsIcon";
import { PasswordInput } from "../components/PasswordInput";
import { SoundSettings } from "../components/SoundSettings";
import "../styles/sound-settings.css";

export default function Login() {
    const { login } = useAuth();
    const nav = useNavigate();
    const [form, setForm] = useState({
        identificador: "",
        password: ""
    });
    const [error, setError] = useState<string | null>(null);
    const [loading, setLoading] = useState(false);
    const [showSoundSettings, setShowSoundSettings] = useState(false);
    type ApiError = {
        status?: number;
        message?: string;
        errors?: Record<string, string>;
    };

    useEffect(() => {
        const handleKeyDown = (e: KeyboardEvent) => {
            if (e.key === "Escape") setShowSoundSettings(false);
        };
        window.addEventListener("keydown", handleKeyDown);
        return () => window.removeEventListener("keydown", handleKeyDown);
    }, []);

    function update(k: string, v: string) {
        setForm((f) => ({ ...f, [k]: v }));
    }

    async function handleSubmit(e: React.FormEvent) {
        e.preventDefault();
        setError(null);
        setLoading(true);

        try {
            await login({
                identificador: form.identificador,
                password: form.password,
            });

            nav(PATHS.HOME, { replace: true });
        } catch (err: unknown) {
            if (err && typeof err === "object") {
                const e = err as ApiError;
                if (e.errors) {
                    const first = Object.values(e.errors)[0];
                    setError(String(first));
                    return;
                }
                if (e.message) {
                    setError(String(e.message));
                    return;
                }
            }
        setError("Error al iniciar sesión.");
        } finally {
            setLoading(false);
        }
    }

    return (
        <>
        <button
            className="settings-toggle-btn"
            onClick={() => setShowSoundSettings(prev => !prev)}
            title="Ajustes de sonido"
            aria-label="Ajustes de sonido"
        >
            <SettingsIcon />
        </button>

        {showSoundSettings && (
            <div className="sound-settings-overlay">
                <div
                    className="sound-settings-backdrop"
                    onClick={() => setShowSoundSettings(false)}
                />
                <SoundSettings />
            </div>
        )}

        <AuthCardLayout title="Acceso a la Partida">
            {error && <div className="error-message">{error}</div>}
            <form
                className="auth-form"
                onSubmit={handleSubmit}
            >
                <div className="input-group">
                    <input
                        type="text"
                        placeholder="Email o Alias del Ladrón"
                        value={form.identificador}
                        onChange={(e) => update("identificador", e.target.value)}
                        required
                    />
                </div>
                <PasswordInput
                    value={form.password}
                    onChange={(e) => update("password", e.target.value)}
                    placeholder="Contraseña Secreta"
                />
                <button type="submit" className="auth-btn" disabled={loading}>
                    {loading ? "Iniciando sesión..." : "Iniciar Sesión"}
                </button>
            </form>
            <div className="auth-switch">
                ¿Nuevo en el gremio?{" "}
                <button onClick={() => nav(PATHS.REGISTER)}>
                    Regístrate
                </button>
            </div>
        </AuthCardLayout>
        </>
    );
}
