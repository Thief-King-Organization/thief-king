import { apiFetch } from "./api";
import { API_ENDPOINTS } from "./endpoints";
import type { ProfileResponse } from "./auth";

export function getProfile() {
    return apiFetch<ProfileResponse>(API_ENDPOINTS.PLAYER.GET_PROFILE);
}