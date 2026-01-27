import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { register } from "../services/auth";
import { PATHS } from "../routes/paths";

export default function Register() {
  const nav = useNavigate();
  const [form, setForm] = useState({
    nombre: "",
    apellidos: "",
    email: "",
    password: "",
    confirm: "",
    alias: "",
  });
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  type ApiError = {
    status?: number;
    message?: string;
    errors?: Record<string, string>;
  };


  function update(k: string, v: string) {
    setForm((f) => ({ ...f, [k]: v }));
  }

  async function onSubmit(e: React.FormEvent) {
      e.preventDefault();
      setError(null);

      if (form.password !== form.confirm) {
        setError("Las contraseñas no coinciden.");
        return;
      }

      setLoading(true);
      try {
          await register({
              nombre: form.nombre,
              apellidos: form.apellidos,
              email: form.email,
              password: form.password,
              alias: form.alias,
          });
          nav(PATHS.LOGIN);
      } catch (err: unknown) {
          if (err && typeof err === "object") {
            const e = err as ApiError;

            // Validación: { errors: { campo: "mensaje" } }
            if (e.errors) {
              const first = Object.values(e.errors)[0];
              setError(String(first));
              return;
            }

            // Conflicto/otros: { message: "..." }
            if (e.message) {
              setError(String(e.message));
              return;
            }
          }
      setError("Error al crear la cuenta.");
      } finally {
          setLoading(false);
      }
  }

  return (
    <div className="auth-bg">
      <div className="auth-overlay">
        <div className="auth-center">
          <div className="auth-stack">
            <div className="auth-title">Thief King</div>
            <div className="auth-card">
            <h1>Crear cuenta</h1>

            <form onSubmit={onSubmit} style={{ display: "grid", gap: 10 }}>
              <label htmlFor="nombre">Nombre</label>
              <input
                id="nombre"
                className="auth-input"
                placeholder="Nombre"
                value={form.nombre}
                onChange={(e) => update("nombre", e.target.value)}
                required
              />
              <label htmlFor="apellidos">Apellidos</label>
              <input
                id="apellidos"
                className="auth-input"
                placeholder="Apellidos"
                value={form.apellidos}
                onChange={(e) => update("apellidos", e.target.value)}
                required
              />
              <label htmlFor="email">Email</label>
              <input
                id="email"
                className="auth-input"
                placeholder="Email"
                type="email"
                value={form.email}
                onChange={(e) => update("email", e.target.value)}
                required
              />
              <label htmlFor="password">Contraseña</label>
              <input
                id="password"
                className="auth-input"
                placeholder="Contraseña"
                type="password"
                value={form.password}
                onChange={(e) => update("password", e.target.value)}
                required
              />
              <label htmlFor="confirm">Confirmar contraseña</label>
              <input
                id="confirm"
                className="auth-input"
                placeholder="Confirmar contraseña"
                type="password"
                value={form.confirm}
                onChange={(e) => update("confirm", e.target.value)}
                required
              />
              <label htmlFor="alias">Alias</label>
              <input
                id="alias"
                className="auth-input"
                placeholder="Alias"
                value={form.alias}
                onChange={(e) => update("alias", e.target.value)}
                required
              />

              {error && <p style={{ color: "crimson" }}>{error}</p>}

              <button className="auth-btn" disabled={loading} type="submit">
                {loading ? "Creando..." : "Crear cuenta"}
              </button>
            </form>

            <p style={{ marginTop: 12 }}>
              ¿Ya tienes cuenta? <Link to={PATHS.LOGIN}>Inicia sesión</Link>
            </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}