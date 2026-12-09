export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

import { LS_TOKEN } from "../auth/authStorage";

type ApiFetchOptions = RequestInit & {
  skipAuthLogout?: boolean;
};

export async function apiFetch<T>(path: string, options?: ApiFetchOptions): Promise<T> {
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
    if (!options?.skipAuthLogout && (res.status === 401 || res.status === 403)) {
        globalThis.dispatchEvent(new Event("auth:logout"));
    }
    const contentType = res.headers.get("content-type") ?? "";
    const data = contentType.includes("application/json") ? await res.json().catch(() => null) : await res.text().catch(() => null);

    const error = new Error((data?.message) ? data.message : `HTTP ${res.status}`);
    throw Object.assign(error, { status: res.status, ...(typeof data === "object" && data ? data : { raw: data }) });
  }

  if (res.status === 204) {
    return undefined as T;
  }

  // Some endpoints answer 200 OK with an empty body; only parse when there is content.
  const body = await res.text();
  return (body ? JSON.parse(body) : undefined) as T;
}