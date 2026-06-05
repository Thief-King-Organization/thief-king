import { createContext } from "react";
import type { LoginRequest, ProfileResponse } from "../services/auth";

export type AuthContextValue = {
  token: string | null;
  user: ProfileResponse | null;
  isAuthenticated: boolean;
  login: (req: LoginRequest) => Promise<void>;
  logout: () => Promise<void>;
  updateUser: (user: ProfileResponse) => void;
};

export const AuthContext = createContext<AuthContextValue | undefined>(undefined);
