export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

import { LS_TOKEN } from "../auth/authStorage";

export async function apiFetch<T>(path: string, options?: RequestInit): Promise<T> {
  const token = localStorage.getItem(LS_TOKEN);
  
  const headers: Record<string, string> = {
    "Content-Type": "application/json",
    ...(options?.headers as Record<string, string>),
  };

  if (token) {
    headers["Authorization"] = `Bearer ${token}`;
  }

  const res = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers,
  });

  if (!res.ok) {
    if (res.status === 401 || res.status === 403) {
        localStorage.removeItem(LS_TOKEN);
        localStorage.removeItem("profile");
        globalThis.location.href = "/login"; 
    }

    const contentType = res.headers.get("content-type") ?? "";
    if (contentType.includes("application/json")) {
      const data = await res.json();
      const error = new Error(data?.message ?? `HTTP ${res.status}`);
      throw Object.assign(error, { status: res.status, ...data });
    }
    const text = await res.text();
    const error = new Error(text || `HTTP ${res.status}`);
    throw Object.assign(error, { status: res.status });
  }

  if (res.status === 204) {
    return undefined as T;
  }

  return (await res.json()) as T;
}