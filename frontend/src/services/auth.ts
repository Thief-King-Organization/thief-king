import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";

export type RegisterRequestDTO = {
  name: string;
  surname: string;
  email: string;
  password: string;
  alias: string;
};

export type LoginRequestDTO = {
  id: string;
  password: string;
};

export type ProfileResponseDTO = {
  id: number;
  name: string;
  surname: string;
  email: string;
  alias: string;
};

export type AuthResponseDTO = {
  token: string;
  user: ProfileResponseDTO;
};

export type UpdateProfileRequestDTO = {
  name?: string;
  surname?: string;
  email?: string;
  alias?: string;
};

export type ChangePasswordRequestDTO = {
  oldPassword: string;
  newPassword: string;
  confirmPassword: string;
};

export function register(req: RegisterRequestDTO) {
  return apiFetch<ProfileResponseDTO>(API_ENDPOINTS.AUTH.REGISTER, {
    method: "POST",
    body: JSON.stringify(req),
  });
}

export function login(req: LoginRequestDTO) {
  return apiFetch<AuthResponseDTO>(API_ENDPOINTS.AUTH.LOGIN, {
    method: "POST",
    body: JSON.stringify(req),
  });
}

export function getProfile() {
  return apiFetch<ProfileResponseDTO>(API_ENDPOINTS.PLAYER.GET_PROFILE);
}

export function updateProfile(req: UpdateProfileRequestDTO) {
  return apiFetch<ProfileResponseDTO>(API_ENDPOINTS.PLAYER.UPDATE_PROFILE, {
    method: "PUT",
    body: JSON.stringify(req),
  });
}

export function changePassword(req: ChangePasswordRequestDTO) {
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


