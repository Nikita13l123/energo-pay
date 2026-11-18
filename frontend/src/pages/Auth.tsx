import { useState, type FormEvent } from "react";
import { errorMessage } from "../api/client";
import { useAuth } from "../context/AuthContext";

export function AuthPage() {
  const { login, register } = useAuth();
  const [registration, setRegistration] = useState(false);
  const [fio, setFio] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      if (registration) await register({ fio, email, password });
      else await login({ email, password });
    } catch (error) {
      setError(errorMessage(error));
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-page">
      <form className="card auth-card" onSubmit={submit}>
        <h1>ЭнергоПэй</h1>
        <p>{registration ? "Регистрация клиента" : "Вход в личный кабинет"}</p>

        {registration && (
          <label>
            ФИО
            <input required maxLength={50} value={fio}
              onChange={(event) => setFio(event.target.value)} />
          </label>
        )}

        <label>
          Email
          <input type="email" required maxLength={100} value={email}
            onChange={(event) => setEmail(event.target.value)} />
        </label>

        <label>
          Пароль
          <input type="password" required minLength={registration ? 8 : undefined}
            maxLength={30} value={password}
            onChange={(event) => setPassword(event.target.value)} />
        </label>

        {error && <p className="error">{error}</p>}

        <button type="submit" disabled={busy}>
          {busy ? "Подождите..." : registration ? "Зарегистрироваться" : "Войти"}
        </button>

        <button type="button" className="secondary" onClick={() => {
          setRegistration(!registration);
          setError("");
        }}>
          {registration ? "У меня уже есть аккаунт" : "Создать аккаунт"}
        </button>
      </form>
    </main>
  );
}
