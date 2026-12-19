import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { api, setToken } from "../api/client";
import type { AuthResponse, UserProfile } from "../api/types";

export default function RegisterPage() {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);
  const navigate = useNavigate();

  async function onSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!email.trim()) {
      setError("Введите email");
      return;
    }
    if (password.length < 8 || password.length > 72) {
      setError("Пароль должен содержать от 8 до 72 символов");
      return;
    }
    setError(null);
    setLoading(true);

    try {
      await api.post<UserProfile>("/api/v1/auth/register", { email, password });
      const login = await api.post<AuthResponse>("/api/v1/auth/login", { email, password });
      setToken(login.accessToken);
      navigate("/app/devvault", { replace: true });
    } catch (requestError) {
      setError(
        requestError instanceof Error ? requestError.message : "Не удалось зарегистрироваться",
      );
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-card">
        <div className="auth-brand">
          <span className="brand-mark">DE</span>
          <span>Developer Ecosystem</span>
        </div>

        <span className="eyebrow">Новый аккаунт</span>
        <h1>Регистрация</h1>
        <p className="muted">Создайте аккаунт и начните собирать свои проекты в одном месте.</p>

        {error ? <div className="alert">{error}</div> : null}

        <form className="form" onSubmit={onSubmit}>
          <label className="field">
            <span>Email</span>
            <input
              type="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              autoComplete="email"
              placeholder="you@example.com"
              maxLength={320}
              required
            />
          </label>

          <label className="field">
            <span>Пароль</span>
            <input
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              autoComplete="new-password"
              placeholder="Минимум 8 символов"
              minLength={8}
              maxLength={72}
              required
            />
          </label>

          <button type="submit" className="button primary" disabled={loading}>
            {loading ? "Создаём..." : "Создать аккаунт"}
          </button>
        </form>

        <p className="auth-footer">
          Уже есть аккаунт? <Link to="/login">Войти</Link>
        </p>
      </section>
    </main>
  );
}
