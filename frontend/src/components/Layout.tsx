import { useState } from "react";
import { NavLink, Outlet } from "react-router-dom";
import { errorMessage } from "../api/client";
import { useAuth } from "../context/AuthContext";

const clientLinks = [
  ["/", "Главная"],
  ["/readings", "Показания"],
  ["/bills", "Платежи"],
  ["/payments", "История платежей"],
  ["/profile", "Профиль"],
] as const;

export function Layout() {
  const { user, logout } = useAuth();
  const [error, setError] = useState("");

  async function signOut() {
    setError("");
    try {
      await logout();
    } catch (error) {
      setError(errorMessage(error));
    }
  }

  const links =
    user?.role === "EMPLOYEE"
      ? ([
          ["/staff", "Клиенты и тариф"],
          ["/profile", "Профиль"],
        ] as const)
      : clientLinks;

  return (
    <>
      <header className="site-header">
        <div>
          <strong>ЭнергоПэй</strong>
          <span> — личный кабинет</span>
        </div>
        <div>
          {user?.fio} <button onClick={signOut}>Выйти</button>
        </div>
      </header>

      <nav className="site-nav">
        {links.map(([to, label]) => (
          <NavLink key={to} to={to} end={to === "/"}>
            {label}
          </NavLink>
        ))}
      </nav>

      {error && <p className="error page-width">{error}</p>}
      <main className="page-width">
        <Outlet />
      </main>
    </>
  );
}
