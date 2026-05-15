import React, { useMemo, useState, useEffect, useCallback } from "react";
import { AuthContext, type AuthContextValue } from "./AuthContext";
import { login as apiLogin, type LoginRequestDTO, type ProfileResponseDTO } from "../services/auth";
import { LS_TOKEN, LS_USER, loadToken, loadUser } from "./authStorage";
import { getActiveLobby, leaveLobby } from "../services/lobby";

export function AuthProvider({ children }: Readonly<{ children: React.ReactNode }>) {
  const [token, setToken] = useState<string | null>(() => loadToken());
  const [user, setUser] = useState<ProfileResponseDTO | null>(() => loadUser<ProfileResponseDTO>());

  async function login(req: LoginRequestDTO) {
    const res = await apiLogin(req); 
    localStorage.setItem(LS_TOKEN, res.token);
    localStorage.setItem(LS_USER, JSON.stringify(res.user));
    setToken(res.token);
    setUser(res.user);
  }

  const logout = useCallback(async () => {
  const currentToken = localStorage.getItem(LS_TOKEN);

  try {
    if (currentToken) {
      const active = await getActiveLobby();
      await leaveLobby(active.id);
    }
  } catch {
    // No active game or already left
  } finally {
    localStorage.removeItem(LS_TOKEN);
    localStorage.removeItem(LS_USER);
    setToken(null);
    setUser(null);
  }
}, []);

  const updateUser = (updatedUser: ProfileResponseDTO) => {
    localStorage.setItem(LS_USER, JSON.stringify(updatedUser));
    setUser(updatedUser);
  };

  useEffect(() => {
    const handleLogout = () => { void logout(); };
    
    globalThis.addEventListener("auth:logout", handleLogout);
    
    return () => {
      globalThis.removeEventListener("auth:logout", handleLogout);
    };
  }, [logout]);

  const value = useMemo<AuthContextValue>(
    () => ({
      token,
      user,
      isAuthenticated: !!token,
      login,
      logout,
      updateUser
    }),
    [token, user, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}