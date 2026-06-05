import { Navigate, Outlet, useLocation } from "react-router-dom";
import { PATHS } from "../routes/paths";
import { useAuth } from "./useAuth";

export default function RequireAuth() {
    const { isAuthenticated } = useAuth();
    const loc = useLocation();

    if (!isAuthenticated) {
        return <Navigate to={PATHS.LOGIN} replace state={{ from: loc.pathname }} />;
    }

    return <Outlet />;
}
