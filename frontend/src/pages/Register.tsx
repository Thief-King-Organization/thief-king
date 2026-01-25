import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { register } from "../services/auth";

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
      // Registro OK -> ir a login (C6.2)
      nav("/login");
    } catch (err: unknown) {
      if (err instanceof Error) {
        setError(err.message);
      } else {
        setError("Error al crear la cuenta.");
      }
    } finally {
      setLoading(false);
    }
  }

  return (
    <div style={{ maxWidth: 420, margin: "40px auto" }}>
      <h1>Crear cuenta</h1>

      <form onSubmit={onSubmit} style={{ display: "grid", gap: 10 }}>
        <input placeholder="Nombre" value={form.nombre} onChange={(e) => update("nombre", e.target.value)} required />
        <input placeholder="Apellidos" value={form.apellidos} onChange={(e) => update("apellidos", e.target.value)} required />
        <input placeholder="Email" type="email" value={form.email} onChange={(e) => update("email", e.target.value)} required />
        <input placeholder="Contraseña" type="password" value={form.password} onChange={(e) => update("password", e.target.value)} required />
        <input placeholder="Confirmar contraseña" type="password" value={form.confirm} onChange={(e) => update("confirm", e.target.value)} required />
        <input placeholder="Alias" value={form.alias} onChange={(e) => update("alias", e.target.value)} required />

        {error && <p style={{ color: "crimson" }}>{error}</p>}

        <button disabled={loading} type="submit">
          {loading ? "Creando..." : "Crear cuenta"}
        </button>
      </form>

      <p style={{ marginTop: 12 }}>
        ¿Ya tienes cuenta? <Link to="/login">Inicia sesión</Link>
      </p>
    </div>
  );
}
