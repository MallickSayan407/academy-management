"use client";
import { createContext, useCallback, useContext, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { ApiError, api, clearCsrf, refreshCsrf } from "./api";

const AuthContext = createContext(null);

export const ROLE_HOME = { ADMIN: "/admin", TEACHER: "/teacher", STUDENT: "/student" };

export function AuthProvider({ children }) {
  const router = useRouter();
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  const loadUser = useCallback(async () => {
    try {
      const me = await api("/api/auth/me");
      setUser(me);
      return me;
    } catch {
      setUser(null);
      return null;
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadUser();
  }, [loadUser]);

  // Any 401 from the API means the session is gone.
  useEffect(() => {
    const onExpired = () => {
      clearCsrf();
      setUser(null);
    };
    window.addEventListener("auth:expired", onExpired);
    return () => window.removeEventListener("auth:expired", onExpired);
  }, []);

  const login = useCallback(async (loginId, password) => {
    await refreshCsrf(); // creates the pre-login session + token
    const me = await api("/api/auth/login", { method: "POST", body: { loginId, password } });
    await refreshCsrf(); // login replaces the session, so fetch the new token
    setUser(me);
    return me;
  }, []);

  const logout = useCallback(async () => {
    try {
      await api("/api/auth/logout", { method: "POST" });
    } catch (e) {
      if (!(e instanceof ApiError)) throw e;
    }
    clearCsrf();
    setUser(null);
    router.replace("/login");
  }, [router]);

  // Backend invalidates the session after a successful password change.
  const changePassword = useCallback(async (payload) => {
    const res = await api("/api/auth/change-password", { method: "POST", body: payload });
    clearCsrf();
    setUser(null);
    return res;
  }, []);

  return (
    <AuthContext.Provider value={{ user, loading, login, logout, changePassword, reload: loadUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error("useAuth must be used inside <AuthProvider>");
  return ctx;
}
