import type { ReactElement } from "react";
import { Navigate, Route, Routes, useLocation } from "react-router-dom";
import { isAuthenticated } from "./api/client";
import Layout from "./components/Layout";
import PlaceholderPage from "./components/PlaceholderPage";
import DevVaultPage from "./pages/DevVaultPage";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";

function RequireAuth({ children }: { children: ReactElement }) {
  const location = useLocation();

  if (!isAuthenticated()) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  return children;
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      <Route
        path="/app"
        element={
          <RequireAuth>
            <Layout />
          </RequireAuth>
        }
      >
        <Route index element={<Navigate to="devvault" replace />} />
        <Route path="devvault" element={<DevVaultPage />} />
        <Route
          path="devpulse"
          element={
            <PlaceholderPage
              title="DevPulse"
              description="Мониторинг сервисов, ошибок и метрик в реальном времени."
            />
          }
        />
        <Route
          path="appdock"
          element={
            <PlaceholderPage
              title="AppDock"
              description="Серверы, контейнеры и история деплоев."
            />
          }
        />
        <Route
          path="safebox"
          element={
            <PlaceholderPage
              title="SafeBox"
              description="Резервные копии, снапшоты и управление релизами."
            />
          }
        />
      </Route>

      <Route path="*" element={<Navigate to="/app" replace />} />
    </Routes>
  );
}
