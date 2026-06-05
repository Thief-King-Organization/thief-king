import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { register } from "../services/auth";
import { PATHS } from "../routes/paths";
import AuthCardLayout from "../components/AuthCardLayout";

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
      setError("Error al crear la cuenta.");
      } finally {
          setLoading(false);
      }
  }

  return (
    <AuthCardLayout title="Firmar el Contrato">
      
      {error && <div className="error-message">{error}</div>}

      <form className="auth-form" onSubmit={onSubmit}>
        
        <div className="input-group">
          <input
            id="nombre"
            type="text"
            placeholder="Nombre"
            value={form.nombre}
            onChange={(e) => update("nombre", e.target.value)}
            required
          />
        </div>

        <div className="input-group">
          <input
            id="apellidos"
            type="text"
            placeholder="Apellidos"
            value={form.apellidos}
            onChange={(e) => update("apellidos", e.target.value)}
            required
          />
        </div>

        <div className="input-group">
          <input
            id="alias"
            type="text"
            placeholder="Alias (Tu nombre clave)"
            value={form.alias}
            onChange={(e) => update("alias", e.target.value)}
            required
            autoComplete="username"
          />
        </div>

        <div className="input-group">
          <input
            id="email"
            type="email"
            placeholder="Correo Electrónico"
            value={form.email}
            onChange={(e) => update("email", e.target.value)}
            required
            autoComplete="email"
          />
        </div>

        <div className="input-group">
          <input
            id="password"
            type="password"
            placeholder="Contraseña"
            value={form.password}
            onChange={(e) => update("password", e.target.value)}
            required
            autoComplete="new-password"
          />
        </div>

        <div className="input-group">
          <input
            id="confirm"
            type="password"
            placeholder="Repetir Contraseña"
            value={form.confirm}
            onChange={(e) => update("confirm", e.target.value)}
            required
            autoComplete="new-password"
          />
        </div>

        <button className="auth-btn" disabled={loading} type="submit">
          {loading ? "Firmando..." : "Unirse al Gremio"}
        </button>
      </form>

      <div className="auth-switch">
        <span>¿Ya eres miembro?</span>
        <button type="button" onClick={() => nav(PATHS.LOGIN)}>
          Entrar
        </button>
      </div>

    </AuthCardLayout>
  );
}