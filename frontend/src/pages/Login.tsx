import { Link, useNavigate } from "react-router-dom";
import { PATHS } from "../routes/paths";
import { useState } from "react";
import { login } from "../services/auth.ts";

export default function Login() {
  const nav = useNavigate();
  const [form, setForm] = useState({
    identificador: "",
    password: ""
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
      setLoading(true);

      try {
          const res = await login({
              identificador: form.identificador,
              password: form.password,
          });

          console.log("Login ok:", res)
          localStorage.setItem("token", res.token);
          localStorage.setItem("profile", JSON.stringify(res.user));

          console.log("NAVEGANDO A HOME...");
          nav(PATHS.HOME, { replace: true });
      } catch (err: unknown) {
        console.log("LOGIN ERROR:", err);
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
    <div className="auth-bg">
      <div className="auth-overlay">
        <div className="auth-center">
          <div className="auth-stack">
            <div className="auth-title">Thief King</div>
            <div className="auth-card">
              <h1>Iniciar sesión</h1>
              <form onSubmit={onSubmit} style={{ display: "grid", gap: 10 }}>
                <label htmlFor="identificador">Escribe tu email o alias</label>
                <input
                  id="identificador"
                  className="auth-input"
                  placeholder="Email o alias"
                  type="text"
                  value={form.identificador}
                  onChange={(e) => update("identificador", e.target.value)}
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

                {error && <p style={{ color: "crimson" }}>{error}</p>}

                <button className="auth-btn" disabled={loading} type="submit">
                  {loading ? "Iniciando..." : "Iniciar sesión"}
                </button>
              </form>
              <p>
                ¿No tienes cuenta? <Link to={PATHS.REGISTER}>Crear cuenta</Link>
              </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
