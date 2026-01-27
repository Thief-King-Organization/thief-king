export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

export async function apiFetch<T>(path: string, options?: RequestInit): Promise<T> {
  const res = await fetch(`${API_BASE_URL}${path}`, {
    headers: { "Content-Type": "application/json", ...(options?.headers ?? {}) },
    ...options,
  });

  if (!res.ok) {
    const contentType = res.headers.get("content-type") ?? "";

    // Si el backend devuelve JSON (ideal), lo parseamos
    if (contentType.includes("application/json")) {
      const data = await res.json(); // ej: { message, errors }
      throw { status: res.status, ...data };
    }

    // Si no es JSON, fallback a texto
    const text = await res.text();
    throw { status: res.status, message: text || `HTTP ${res.status}` };
  }

  // Si NO hay contenido (204), evita res.json() que revienta
  if (res.status === 204) {
    return undefined as T;
  }

  return (await res.json()) as T;
}

