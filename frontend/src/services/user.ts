import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";
import type { ProfileResponseDTO } from "./auth";

export function getProfile() {
    return apiFetch<ProfileResponseDTO>(API_ENDPOINTS.PLAYER.GET_PROFILE);
}