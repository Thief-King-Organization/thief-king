import { Link } from "react-router-dom";

export default function Login() {
  return (
    <div style={{ maxWidth: 420, margin: "40px auto" }}>
      <h1>Iniciar sesión</h1>
      <p>(C6.2 se implementa después)</p>
      <p>
        ¿No tienes cuenta? <Link to="/register">Crear cuenta</Link>
      </p>
    </div>
  );
}
