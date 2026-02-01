export const LS_TOKEN = "token";
export const LS_USER = "user";

export function loadToken(): string | null {
  return localStorage.getItem(LS_TOKEN);
}

export function loadUser<T>(): T | null {
  const raw = localStorage.getItem(LS_USER);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as T;
  } catch {
    localStorage.removeItem(LS_USER);
    return null;
  }
}
