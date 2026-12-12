import type { ReactElement } from "react";
import { Navigate, Route, Routes, useLocation } from "react-router-dom";
import { isAuthenticated } from "./api/client";
import Layout from "./components/Layout";
import AppDockPage from "./pages/AppDockPage";
import DevPulsePage from "./pages/DevPulsePage";
import DevVaultPage from "./pages/DevVaultPage";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import SafeBoxPage from "./pages/SafeBoxPage";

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
        <Route path="devpulse" element={<DevPulsePage />} />
        <Route path="appdock" element={<AppDockPage />} />
        <Route path="safebox" element={<SafeBoxPage />} />
      </Route>

      <Route path="*" element={<Navigate to="/app" replace />} />
    </Routes>
  );
}
