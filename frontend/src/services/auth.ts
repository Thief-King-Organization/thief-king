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

export type UpdateProfileRequest = {
  nombre?: string;
  apellidos?: string;
  email?: string;
  alias?: string;
};

export type ChangePasswordRequest = {
  oldPassword: string;
  newPassword: string;
  confirmPassword: string;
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

export function getProfile() {
  return apiFetch<ProfileResponse>(API_ENDPOINTS.PLAYER.GET_PROFILE);
}

export function updateProfile(req: UpdateProfileRequest) {
  return apiFetch<ProfileResponse>(API_ENDPOINTS.PLAYER.UPDATE_PROFILE, {
    method: "PUT",
    body: JSON.stringify(req),
  });
}

export function changePassword(req: ChangePasswordRequest) {
  return apiFetch<void>(API_ENDPOINTS.PLAYER.CHANGE_PASSWORD, {
    method: "PUT",
    body: JSON.stringify(req),
  });
}

export function deleteAccount() {
  return apiFetch<void>(API_ENDPOINTS.PLAYER.DELETE_ACCOUNT, {
    method: "DELETE",
  });
}


