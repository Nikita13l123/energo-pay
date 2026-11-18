import { createContext, useContext, useEffect, useState, type ReactNode } from "react";
import { api } from "../api/service";
import type { Credentials, Registration, User } from "../types";

interface AuthContextValue {
  user: User | null;
  login: (body: Credentials) => Promise<void>;
  register: (body: Registration) => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>();

  useEffect(() => {
    const controller = new AbortController();

    api.me(controller.signal)
      .then(setUser)
      .catch(() => setUser(null));

    const sessionExpired = () => setUser(null);
    window.addEventListener("session-expired", sessionExpired);

    return () => {
      controller.abort();
      window.removeEventListener("session-expired", sessionExpired);
    };
  }, []);

  if (user === undefined) {
    return <p className="page-width">Загрузка...</p>;
  }

  async function login(body: Credentials) {
    setUser(await api.login(body));
  }

  async function register(body: Registration) {
    await api.register(body);
    await login(body);
  }

  async function logout() {
    await api.logout();
    setUser(null);
  }

  return (
    <AuthContext.Provider value={{ user, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error("AuthProvider отсутствует");
  return context;
}
