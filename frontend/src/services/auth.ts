import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";

export type RegisterRequest = {
  nombre: string;
  apellidos: string;
  email: string;
  password: string;
  alias: string;
};

export type LoginRequest = {
  identificador: string;
  password: string;
};

export type ProfileResponse = {
  id: number;
  nombre: string;
  apellidos: string;
  email: string;
  alias: string;
};

export type AuthResponse = {
  token: string;
  user: ProfileResponse;
};

export function register(req: RegisterRequest) {
  return apiFetch<ProfileResponse>(API_ENDPOINTS.AUTH.REGISTER, {
    method: "POST",
    body: JSON.stringify(req),
  });
}

export function login(req: LoginRequest) {
  return apiFetch<AuthResponse>(API_ENDPOINTS.AUTH.LOGIN, {
    method: "POST",
    body: JSON.stringify(req),
  });
}
