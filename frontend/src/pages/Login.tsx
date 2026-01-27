import { Link } from "react-router-dom";
import { PATHS } from "../routes/paths";

export default function Login() {
  return (
    <div className="auth-bg">
      <div className="auth-overlay">
        <div className="auth-center">
          <div className="auth-stack">
            <div className="auth-title">Thief King</div>
            <div className="auth-card">
              <h1>Iniciar sesión</h1>
            <p>(C6.2 se implementa después)</p>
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
