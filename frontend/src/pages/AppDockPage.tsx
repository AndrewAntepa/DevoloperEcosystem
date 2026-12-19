import { useCallback, useEffect, useState, type FormEvent } from "react";
import { api } from "../api/client";
import type {
  Deployment,
  DeploymentStatus,
  Environment,
  Server,
} from "../api/types";
import ProjectSelect from "../components/ProjectSelect";
import { useProjects } from "../hooks/useProjects";
import { errorText, formatDate } from "../utils/format";

const ENVIRONMENTS: Environment[] = ["DEV", "STAGING", "PROD"];
const STATUSES: DeploymentStatus[] = [
  "PENDING",
  "IN_PROGRESS",
  "SUCCESS",
  "FAILED",
  "ROLLED_BACK",
];

export default function AppDockPage() {
  const { projects, error: projectsError } = useProjects();
  const [servers, setServers] = useState<Server[]>([]);
  const [serversLoading, setServersLoading] = useState(true);
  const [deployments, setDeployments] = useState<Deployment[]>([]);
  const [deploymentsLoading, setDeploymentsLoading] = useState(true);
  const [serverName, setServerName] = useState("");
  const [serverHost, setServerHost] = useState("");
  const [serverEnvironment, setServerEnvironment] = useState<Environment>("DEV");
  const [deploymentServerId, setDeploymentServerId] = useState("");
  const [deploymentProjectId, setDeploymentProjectId] = useState("");
  const [deploymentVersion, setDeploymentVersion] = useState("1.0.0");
  const [deploymentStatus, setDeploymentStatus] = useState<DeploymentStatus>("SUCCESS");
  const [deploymentLogOutput, setDeploymentLogOutput] = useState("");
  const [projectFilter, setProjectFilter] = useState("");
  const [serverFilter, setServerFilter] = useState("");
  const [savingServer, setSavingServer] = useState(false);
  const [savingDeployment, setSavingDeployment] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadServers = useCallback(async () => {
    setServersLoading(true);
    try {
      setServers(await api.get<Server[]>("/api/v1/appdock/servers"));
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setServersLoading(false);
    }
  }, []);

  const loadDeployments = useCallback(async () => {
    setDeploymentsLoading(true);
    try {
      const params = new URLSearchParams();
      if (projectFilter) {
        params.set("projectId", projectFilter);
      }
      if (serverFilter) {
        params.set("serverId", serverFilter);
      }
      const query = params.toString();
      setDeployments(
        await api.get<Deployment[]>(
          `/api/v1/appdock/deployments${query ? `?${query}` : ""}`,
        ),
      );
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setDeploymentsLoading(false);
    }
  }, [projectFilter, serverFilter]);

  useEffect(() => {
    void loadServers();
  }, [loadServers]);

  useEffect(() => {
    void loadDeployments();
  }, [loadDeployments]);

  async function createServer(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!serverName.trim() || !serverHost.trim()) {
      setError("Название и host сервера обязательны");
      return;
    }
    if (serverName.trim().length > 255 || serverHost.trim().length > 255) {
      setError("Название и host сервера не должны превышать 255 символов");
      return;
    }

    setSavingServer(true);
    setError(null);

    try {
      await api.post<Server>("/api/v1/appdock/servers", {
        name: serverName.trim(),
        host: serverHost.trim(),
        environment: serverEnvironment,
      });
      setServerName("");
      setServerHost("");
      await loadServers();
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setSavingServer(false);
    }
  }

  async function createDeployment(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!deploymentServerId) {
      setError("Выберите сервер");
      return;
    }
    if (!deploymentVersion.trim()) {
      setError("Версия обязательна");
      return;
    }
    if (deploymentVersion.trim().length > 100) {
      setError("Версия не должна превышать 100 символов");
      return;
    }
    if (deploymentLogOutput.length > 100000) {
      setError("Лог деплоя не должен превышать 100000 символов");
      return;
    }

    setSavingDeployment(true);
    setError(null);

    try {
      await api.post<Deployment>("/api/v1/appdock/deployments", {
        serverId: deploymentServerId,
        projectId: deploymentProjectId || undefined,
        version: deploymentVersion.trim(),
        status: deploymentStatus,
        logOutput: deploymentLogOutput.trim() || undefined,
      });
      setDeploymentVersion("1.0.0");
      setDeploymentLogOutput("");
      await loadDeployments();
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setSavingDeployment(false);
    }
  }

  function serverLabel(serverId: string): string {
    return servers.find((server) => server.id === serverId)?.name ?? "Сервер";
  }

  function projectLabel(projectId: string | null): string {
    if (!projectId) {
      return "Без проекта";
    }
    return projects.find((project) => project.id === projectId)?.name ?? "Проект";
  }

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <span className="eyebrow">AppDock</span>
          <h1>Деплои</h1>
          <p className="muted">Серверы, окружения и история релизов приложения.</p>
        </div>
      </header>

      {projectsError ? <div className="alert">{projectsError}</div> : null}
      {error ? <div className="alert">{error}</div> : null}

      <div className="module-layout wide-right">
        <div className="stack">
          <form className="card" onSubmit={createServer}>
            <div className="card-heading">
              <div>
                <span className="eyebrow">Инфраструктура</span>
                <h2>Новый сервер</h2>
              </div>
            </div>

            <div className="form">
              <label className="field">
                <span>Название</span>
                <input
                  value={serverName}
                  onChange={(event) => setServerName(event.target.value)}
                  placeholder="Production API"
                  maxLength={255}
                  required
                />
              </label>

              <label className="field">
                <span>Host</span>
                <input
                  value={serverHost}
                  onChange={(event) => setServerHost(event.target.value)}
                  placeholder="api.example.com"
                  maxLength={255}
                  required
                />
              </label>

              <label className="field">
                <span>Окружение</span>
                <select
                  value={serverEnvironment}
                  onChange={(event) =>
                    setServerEnvironment(event.target.value as Environment)
                  }
                >
                  {ENVIRONMENTS.map((environment) => (
                    <option key={environment} value={environment}>
                      {environment}
                    </option>
                  ))}
                </select>
              </label>

              <button type="submit" className="button primary" disabled={savingServer}>
                {savingServer ? "Создаём..." : "Добавить сервер"}
              </button>
            </div>
          </form>

          <div className="card">
            <div className="section-heading">
              <h2>Серверы</h2>
              <span className="counter">{servers.length}</span>
            </div>

            {serversLoading ? (
              <div className="empty-state compact">Загружаем серверы...</div>
            ) : servers.length === 0 ? (
              <div className="empty-state compact">Серверов пока нет.</div>
            ) : (
              <div className="entity-list">
                {servers.map((server) => (
                  <article className="entity-row" key={server.id}>
                    <div className="entity-main">
                      <div className="entity-title">
                        <strong>{server.name}</strong>
                        <span className={`chip env-${server.environment.toLowerCase()}`}>
                          {server.environment}
                        </span>
                      </div>
                      <span className="muted small">{server.host}</span>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </div>
        </div>

        <div className="stack">
          <form className="card" onSubmit={createDeployment}>
            <div className="card-heading">
              <div>
                <span className="eyebrow">Deployment</span>
                <h2>Зарегистрировать деплой</h2>
              </div>
            </div>

            <div className="notice">
              После деплоя SafeBox автоматически создаст запись о релизе.
            </div>

            <div className="form-grid">
              <label className="field">
                <span>Сервер</span>
                <select
                  value={deploymentServerId}
                  onChange={(event) => setDeploymentServerId(event.target.value)}
                  required
                >
                  <option value="">Выберите сервер</option>
                  {servers.map((server) => (
                    <option key={server.id} value={server.id}>
                      {server.name} · {server.environment}
                    </option>
                  ))}
                </select>
              </label>

              <ProjectSelect
                projects={projects}
                value={deploymentProjectId}
                onChange={setDeploymentProjectId}
                label="Проект (опционально)"
                emptyLabel="Без проекта"
              />

              <label className="field">
                <span>Версия</span>
                <input
                  value={deploymentVersion}
                  onChange={(event) => setDeploymentVersion(event.target.value)}
                  placeholder="1.0.0"
                  maxLength={100}
                  required
                />
              </label>

              <label className="field">
                <span>Статус</span>
                <select
                  value={deploymentStatus}
                  onChange={(event) =>
                    setDeploymentStatus(event.target.value as DeploymentStatus)
                  }
                >
                  {STATUSES.map((status) => (
                    <option key={status} value={status}>
                      {status}
                    </option>
                  ))}
                </select>
              </label>

              <label className="field full">
                <span>Лог деплоя (опционально)</span>
                <textarea
                  value={deploymentLogOutput}
                  onChange={(event) => setDeploymentLogOutput(event.target.value)}
                  rows={3}
                  maxLength={100000}
                  placeholder="Вывод сборки или деплоя"
                />
              </label>
            </div>

            <div className="form-actions">
              <button
                type="submit"
                className="button primary"
                disabled={savingDeployment || servers.length === 0}
              >
                {savingDeployment ? "Деплоим..." : "Зарегистрировать"}
              </button>
            </div>
          </form>

          <div className="card">
            <div className="section-heading with-toolbar">
              <div className="section-heading">
                <h2>История деплоев</h2>
                <span className="counter">{deployments.length}</span>
              </div>
              <div className="filter-bar">
                <ProjectSelect
                  projects={projects}
                  value={projectFilter}
                  onChange={setProjectFilter}
                />
                <label className="field">
                  <span>Сервер</span>
                  <select
                    value={serverFilter}
                    onChange={(event) => setServerFilter(event.target.value)}
                  >
                    <option value="">Все серверы</option>
                    {servers.map((server) => (
                      <option key={server.id} value={server.id}>
                        {server.name}
                      </option>
                    ))}
                  </select>
                </label>
              </div>
            </div>

            {deploymentsLoading ? (
              <div className="empty-state compact">Загружаем деплои...</div>
            ) : deployments.length === 0 ? (
              <div className="empty-state compact">Деплоев пока нет.</div>
            ) : (
              <div className="entity-list">
                {deployments.map((deployment) => (
                  <article className="entity-row" key={deployment.id}>
                    <div className="entity-main">
                      <div className="entity-title">
                        <strong>v{deployment.version}</strong>
                        <span className={`chip status-${deployment.status.toLowerCase()}`}>
                          {deployment.status}
                        </span>
                      </div>
                      <span className="muted small">
                        {serverLabel(deployment.serverId)} · {projectLabel(deployment.projectId)} ·{" "}
                        {formatDate(deployment.deployedAt)}
                      </span>
                      {deployment.previousDeploymentId ? (
                        <span className="muted small">
                          previous deployment: {deployment.previousDeploymentId.slice(0, 8)}
                        </span>
                      ) : null}
                      {deployment.logOutput ? (
                        <details className="stack-trace">
                          <summary>Лог деплоя</summary>
                          <pre>{deployment.logOutput}</pre>
                        </details>
                      ) : null}
                    </div>
                  </article>
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </section>
  );
}
