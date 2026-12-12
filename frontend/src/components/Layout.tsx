import { useEffect, useState } from "react";
import { NavLink, Outlet, useNavigate } from "react-router-dom";
import { api, clearToken } from "../api/client";
import type { ModuleStatus } from "../api/types";

const MODULES = [
  { key: "devvault", label: "DevVault", path: "devvault", note: "Проекты" },
  { key: "devpulse", label: "DevPulse", path: "devpulse", note: "Мониторинг" },
  { key: "appdock", label: "AppDock", path: "appdock", note: "Деплои" },
  { key: "safebox", label: "SafeBox", path: "safebox", note: "Бэкапы" },
] as const;

export default function Layout() {
  const [modules, setModules] = useState<ModuleStatus[]>([]);
  const [loadingModules, setLoadingModules] = useState(true);
  const [modulesError, setModulesError] = useState<string | null>(null);
  const navigate = useNavigate();

  useEffect(() => {
    let active = true;

    api
      .get<ModuleStatus[]>("/api/v1/core/modules")
      .then((result) => {
        if (active) {
          setModules(result);
        }
      })
      .catch((error: unknown) => {
        if (active) {
          setModulesError(error instanceof Error ? error.message : "Не удалось загрузить модули");
        }
      })
      .finally(() => {
        if (active) {
          setLoadingModules(false);
        }
      });

    return () => {
      active = false;
    };
  }, []);

  function statusFor(name: string): boolean | undefined {
    return modules.find((module) => module.name === name)?.enabled;
  }

  function logout() {
    clearToken();
    navigate("/login", { replace: true });
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <span className="brand-mark">DE</span>
          <div>
            <strong>Developer Ecosystem</strong>
            <span className="brand-subtitle">modular workspace</span>
          </div>
        </div>

        <div className="sidebar-section-label">Модули</div>
        <nav className="module-nav" aria-label="Модули платформы">
          {MODULES.map((module) => {
            const enabled = statusFor(module.key);
            return (
              <NavLink
                key={module.key}
                to={`/app/${module.path}`}
                className={({ isActive }) => `nav-link${isActive ? " active" : ""}`}
              >
                <span className="nav-link-text">
                  <span>{module.label}</span>
                  <small>{module.note}</small>
                </span>
                <span
                  className={`module-status ${
                    enabled === undefined ? "unknown" : enabled ? "on" : "off"
                  }`}
                >
                  {loadingModules
                    ? "..."
                    : enabled === undefined
                      ? "n/a"
                      : enabled
                        ? "enabled"
                        : "disabled"}
                </span>
              </NavLink>
            );
          })}
        </nav>

        {modulesError ? <p className="sidebar-error">{modulesError}</p> : null}

        <div className="sidebar-footer">
          <span className="sidebar-footer-label">Сессия</span>
          <button type="button" className="button ghost small" onClick={logout}>
            Выйти
          </button>
        </div>
      </aside>

      <main className="content">
        <Outlet />
      </main>
    </div>
  );
}
