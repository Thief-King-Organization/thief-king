import React, { useMemo, useState } from "react";
import { AuthContext, type AuthContextValue } from "./AuthContext";
import { login as apiLogin, type LoginRequest, type ProfileResponse } from "../services/auth";
import { LS_TOKEN, LS_USER, loadToken, loadUser } from "./authStorage";
import type { AuthResponse } from "../services/auth";

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [token, setToken] = useState<string | null>(() => loadToken());
  const [user, setUser] = useState<ProfileResponse | null>(() => loadUser<ProfileResponse>());

  async function login(req: LoginRequest) {
    const res = (await apiLogin(req)) as unknown as AuthResponse;
    localStorage.setItem(LS_TOKEN, res.token);
    localStorage.setItem(LS_USER, JSON.stringify(res.user));
    setToken(res.token);
    setUser(res.user);
  }

  function logout() {
    localStorage.removeItem(LS_TOKEN);
    localStorage.removeItem(LS_USER);
    setToken(null);
    setUser(null);
  }

  const value = useMemo<AuthContextValue>(
    () => ({
      token,
      user,
      isAuthenticated: !!token,
      login,
      logout,
    }),
    [token, user]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
