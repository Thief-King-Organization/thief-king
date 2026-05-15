import { createContext } from "react";
import type { LoginRequestDTO, ProfileResponseDTO } from "../services/auth";

export type AuthContextValue = {
  token: string | null;
  user: ProfileResponseDTO | null;
  isAuthenticated: boolean;
  login: (req: LoginRequestDTO) => Promise<void>;
  logout: () => Promise<void>;
  updateUser: (user: ProfileResponseDTO) => void;
};

export const AuthContext = createContext<AuthContextValue | undefined>(undefined);
