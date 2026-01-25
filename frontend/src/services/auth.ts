import { apiFetch } from "./api";

export type RegisterRequest = {
  nombre: string;
  apellidos: string;
  email: string;
  password: string;
  alias: string;
};

export type ProfileResponse = {
  id: number;
  nombre: string;
  apellidos: string;
  email: string;
  alias: string;
};

export function register(req: RegisterRequest) {
  return apiFetch<ProfileResponse>("/api/auth/register", {
    method: "POST",
    body: JSON.stringify(req),
  });
}
