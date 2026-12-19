import { useCallback, useEffect, useState, type FormEvent } from "react";
import { ApiError, api } from "../api/client";
import type {
  CreatedService,
  ErrorEvent,
  ErrorGroup,
  ErrorLevel,
  ErrorStats,
  MonitoredService,
} from "../api/types";
import ProjectSelect from "../components/ProjectSelect";
import { useProjects } from "../hooks/useProjects";
import { errorText, formatDate } from "../utils/format";

const LEVELS: ErrorLevel[] = ["DEBUG", "INFO", "WARN", "ERROR", "CRITICAL", "FATAL"];

export default function DevPulsePage() {
  const { projects, error: projectsError } = useProjects();
  const [projectFilter, setProjectFilter] = useState("");
  const [services, setServices] = useState<MonitoredService[]>([]);
  const [servicesLoading, setServicesLoading] = useState(true);
  const [selectedService, setSelectedService] = useState<MonitoredService | null>(null);
  const [errors, setErrors] = useState<ErrorEvent[]>([]);
  const [errorsLoading, setErrorsLoading] = useState(false);
  const [errorLevelFilter, setErrorLevelFilter] = useState<ErrorLevel | "">("");
  const [viewMode, setViewMode] = useState<"events" | "groups">("events");
  const [errorGroups, setErrorGroups] = useState<ErrorGroup[]>([]);
  const [errorGroupsLoading, setErrorGroupsLoading] = useState(false);
  const [stats, setStats] = useState<ErrorStats | null>(null);
  const [statsLoading, setStatsLoading] = useState(false);
  const [serviceName, setServiceName] = useState("");
  const [serviceProjectId, setServiceProjectId] = useState("");
  const [createdService, setCreatedService] = useState<CreatedService | null>(null);
  const [copied, setCopied] = useState(false);
  const [testApiKey, setTestApiKey] = useState("");
  const [testLevel, setTestLevel] = useState<ErrorLevel>("ERROR");
  const [testMessage, setTestMessage] = useState("Test error from DevPulse UI");
  const [testStackTrace, setTestStackTrace] = useState("");
  const [testResult, setTestResult] = useState<string | null>(null);
  const [keyNotice, setKeyNotice] = useState<string | null>(null);
  const [keyActionLoading, setKeyActionLoading] = useState<"rotate" | "revoke" | null>(null);
  const [saving, setSaving] = useState(false);
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadServices = useCallback(async () => {
    setServicesLoading(true);
    setError(null);

    try {
      const query = projectFilter
        ? `?projectId=${encodeURIComponent(projectFilter)}`
        : "";
      setServices(await api.get<MonitoredService[]>(`/api/v1/devpulse/services${query}`));
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setServicesLoading(false);
    }
  }, [projectFilter]);

  const loadErrors = useCallback(
    async (service: MonitoredService, levelFilter: ErrorLevel | "" = "") => {
      setErrorsLoading(true);
      setError(null);

      try {
        const query = levelFilter ? `?level=${encodeURIComponent(levelFilter)}` : "";
        setErrors(
          await api.get<ErrorEvent[]>(
            `/api/v1/devpulse/services/${service.id}/errors${query}`,
          ),
        );
      } catch (requestError) {
        setError(errorText(requestError));
      } finally {
        setErrorsLoading(false);
      }
    },
    [],
  );

  const loadGroups = useCallback(async (service: MonitoredService) => {
    setErrorGroupsLoading(true);
    try {
      setErrorGroups(
        await api.get<ErrorGroup[]>(`/api/v1/devpulse/services/${service.id}/error-groups`),
      );
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setErrorGroupsLoading(false);
    }
  }, []);

  const loadStats = useCallback(async (service: MonitoredService) => {
    setStatsLoading(true);
    try {
      setStats(
        await api.get<ErrorStats>(`/api/v1/devpulse/services/${service.id}/stats`),
      );
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setStatsLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadServices();
  }, [loadServices]);

  useEffect(() => {
    if (!selectedService) {
      return;
    }
    void loadErrors(selectedService, errorLevelFilter);
  }, [selectedService, errorLevelFilter, loadErrors]);

  useEffect(() => {
    if (!selectedService) {
      return;
    }
    void loadGroups(selectedService);
    void loadStats(selectedService);
  }, [selectedService, loadGroups, loadStats]);

  async function createService(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const name = serviceName.trim();
    if (!name) {
      setError("Название сервиса обязательно");
      return;
    }

    setSaving(true);
    setError(null);
    setTestResult(null);

    try {
      const created = await api.post<CreatedService>("/api/v1/devpulse/services", {
        name,
        projectId: serviceProjectId || undefined,
      });
      setCreatedService(created);
      setTestApiKey(created.apiKey);
      setServiceName("");
      setServiceProjectId(projectFilter);
      setSelectedService(null);
      setErrors([]);
      setErrorGroups([]);
      setStats(null);
      await loadServices();
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setSaving(false);
    }
  }

  async function copyApiKey() {
    if (!createdService) {
      return;
    }

    try {
      await navigator.clipboard.writeText(createdService.apiKey);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      setError("Не удалось скопировать ключ. Скопируйте его вручную.");
    }
  }

  function selectService(service: MonitoredService) {
    if (selectedService?.id === service.id) {
      void loadErrors(service, errorLevelFilter);
      void loadGroups(service);
      void loadStats(service);
      return;
    }
    setSelectedService(service);
  }

  async function rotateServiceKey() {
    if (!selectedService) {
      return;
    }

    setKeyActionLoading("rotate");
    setError(null);
    setKeyNotice(null);

    try {
      const rotated = await api.post<CreatedService>(
        `/api/v1/devpulse/services/${selectedService.id}/rotate-key`,
      );
      setCreatedService(rotated);
      setTestApiKey(rotated.apiKey);
      setSelectedService({
        id: rotated.id,
        ownerId: rotated.ownerId,
        projectId: rotated.projectId,
        name: rotated.name,
        createdAt: rotated.createdAt,
      });
      setKeyNotice("Ключ ротирован. Старый ключ больше не действует.");
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setKeyActionLoading(null);
    }
  }

  async function revokeServiceKey() {
    if (!selectedService) {
      return;
    }

    setKeyActionLoading("revoke");
    setError(null);
    setKeyNotice(null);

    try {
      await api.post<void>(`/api/v1/devpulse/services/${selectedService.id}/revoke-key`);
      setCreatedService(null);
      setTestApiKey("");
      setKeyNotice("Ключ отозван. Запросы с ним больше не принимаются.");
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setKeyActionLoading(null);
    }
  }

  async function sendTestError(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!testApiKey.trim()) {
      setError("Введите API key сервиса");
      return;
    }
    if (!testMessage.trim()) {
      setError("Сообщение обязательно");
      return;
    }
    if (testMessage.length > 1000) {
      setError("Сообщение не должно превышать 1000 символов");
      return;
    }
    if (testStackTrace.length > 10000) {
      setError("Stack trace не должен превышать 10000 символов");
      return;
    }

    setSending(true);
    setError(null);
    setTestResult(null);

    try {
      const created = await api.post<ErrorEvent>(
        "/api/v1/devpulse/ingest/errors",
        {
          level: testLevel,
          message: testMessage.trim(),
          stackTrace: testStackTrace.trim() || undefined,
          occurredAt: new Date().toISOString(),
        },
        { "X-API-Key": testApiKey.trim() },
      );

      setTestResult(`Ошибка принята: ${created.id}`);
      if (selectedService?.id === created.serviceId) {
        await Promise.all([
          loadErrors(selectedService, errorLevelFilter),
          loadGroups(selectedService),
          loadStats(selectedService),
        ]);
      }
    } catch (requestError) {
      if (requestError instanceof ApiError && requestError.status === 429) {
        setError("429 Too Many Requests: лимит ingest исчерпан. Подождите минуту.");
      } else {
        setError(errorText(requestError));
      }
    } finally {
      setSending(false);
    }
  }

  function projectName(projectId: string | null): string {
    if (!projectId) {
      return "Без проекта";
    }
    return projects.find((project) => project.id === projectId)?.name ?? "Проект";
  }

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <span className="eyebrow">DevPulse</span>
          <h1>Мониторинг</h1>
          <p className="muted">Сервисы, API-ключи и последние ошибки в одном экране.</p>
        </div>
      </header>

      {projectsError ? <div className="alert">{projectsError}</div> : null}
      {error ? <div className="alert">{error}</div> : null}

      <div className="module-layout">
        <div className="stack">
          <form className="card" onSubmit={createService}>
            <div className="card-heading">
              <div>
                <span className="eyebrow">Новый сервис</span>
                <h2>Подключить сервис</h2>
              </div>
            </div>

            <div className="form-grid">
              <label className="field">
                <span>Название</span>
                <input
                  value={serviceName}
                  onChange={(event) => setServiceName(event.target.value)}
                  placeholder="Production API"
                  maxLength={255}
                  required
                />
              </label>

              <ProjectSelect
                projects={projects}
                value={serviceProjectId}
                onChange={setServiceProjectId}
                label="Проект (опционально)"
                emptyLabel="Без проекта"
              />
            </div>

            <div className="form-actions">
              <button type="submit" className="button primary" disabled={saving}>
                {saving ? "Создаём..." : "Создать сервис"}
              </button>
            </div>
          </form>

          <div className="card">
            <div className="section-heading with-toolbar">
              <div className="section-heading">
                <h2>Сервисы</h2>
                <span className="counter">{services.length}</span>
              </div>
              <div className="filter-bar">
                <ProjectSelect
                  projects={projects}
                  value={projectFilter}
                  onChange={(value) => {
                    setProjectFilter(value);
                    setSelectedService(null);
                    setErrors([]);
                    setErrorGroups([]);
                    setStats(null);
                  }}
                />
              </div>
            </div>

            {servicesLoading ? (
              <div className="empty-state">Загружаем сервисы...</div>
            ) : services.length === 0 ? (
              <div className="empty-state">Сервисов пока нет. Создайте первый выше.</div>
            ) : (
              <div className="entity-list">
                {services.map((service) => (
                  <article
                    key={service.id}
                    className={`entity-row${selectedService?.id === service.id ? " selected" : ""}`}
                  >
                    <div className="entity-main">
                      <div className="entity-title">
                        <strong>{service.name}</strong>
                        <span className="chip">{projectName(service.projectId)}</span>
                      </div>
                      <span className="muted small">{formatDate(service.createdAt)}</span>
                    </div>
                    <button
                      type="button"
                      className="button ghost small"
                      onClick={() => selectService(service)}
                    >
                      Ошибки
                    </button>
                  </article>
                ))}
              </div>
            )}
          </div>
        </div>

        <aside className="stack">
          {createdService ? (
            <div className="card key-card">
              <div className="card-heading">
                <div>
                  <span className="eyebrow">API key</span>
                  <h2>Ключ создан</h2>
                </div>
                <button
                  type="button"
                  className="icon-button"
                  aria-label="Скрыть ключ"
                  onClick={() => setCreatedService(null)}
                >
                  ×
                </button>
              </div>
              <p className="notice">
                Ключ показывается один раз. Сохраните его — после обновления страницы
                восстановить нельзя.
              </p>
              <code className="api-key">{createdService.apiKey}</code>
              <button type="button" className="button ghost small" onClick={copyApiKey}>
                {copied ? "Скопировано" : "Копировать"}
              </button>
            </div>
          ) : null}

          <div className="card">
            <div className="section-heading">
              <h2>Ошибки</h2>
              {selectedService ? <span className="chip">{selectedService.name}</span> : null}
            </div>

            {selectedService ? (
              <div className="form-actions">
                <button
                  type="button"
                  className="button ghost small"
                  onClick={() => void rotateServiceKey()}
                  disabled={keyActionLoading !== null}
                >
                  {keyActionLoading === "rotate" ? "Ротируем..." : "Ротировать ключ"}
                </button>
                <button
                  type="button"
                  className="button danger small"
                  onClick={() => void revokeServiceKey()}
                  disabled={keyActionLoading !== null}
                >
                  {keyActionLoading === "revoke" ? "Отзываем..." : "Отозвать ключ"}
                </button>
              </div>
            ) : null}

            {keyNotice ? <div className="notice">{keyNotice}</div> : null}

            {!selectedService ? (
              <div className="empty-state compact">
                Выберите сервис в списке, чтобы увидеть последние ошибки.
              </div>
            ) : (
              <>
                <div className="metrics" aria-label="Статистика ошибок">
                  <div className="metric">
                    <strong>{stats?.totalErrors ?? 0}</strong>
                    <span>всего ошибок</span>
                  </div>
                  <div className="metric">
                    <strong>{stats?.uniqueGroups ?? 0}</strong>
                    <span>групп</span>
                  </div>
                  {stats
                    ? LEVELS.filter(
                        (level) => (stats.countsByLevel[level] ?? 0) > 0,
                      ).map((level) => (
                        <span className="chip" key={level}>
                          {level}: {stats.countsByLevel[level]}
                        </span>
                      ))
                    : null}
                </div>
                {statsLoading ? (
                  <span className="muted small">Загружаем статистику...</span>
                ) : null}

                <div className="filter-bar">
                  <label className="field">
                    <span>Уровень</span>
                    <select
                      aria-label="Фильтр по уровню"
                      value={errorLevelFilter}
                      onChange={(event) =>
                        setErrorLevelFilter(event.target.value as ErrorLevel | "")
                      }
                    >
                      <option value="">Все уровни</option>
                      {LEVELS.map((level) => (
                        <option key={level} value={level}>
                          {level}
                        </option>
                      ))}
                    </select>
                  </label>
                  <div className="card-actions">
                    <button
                      type="button"
                      className={`button small ${
                        viewMode === "events" ? "primary" : "ghost"
                      }`}
                      aria-pressed={viewMode === "events"}
                      onClick={() => setViewMode("events")}
                    >
                      События
                    </button>
                    <button
                      type="button"
                      className={`button small ${
                        viewMode === "groups" ? "primary" : "ghost"
                      }`}
                      aria-pressed={viewMode === "groups"}
                      onClick={() => setViewMode("groups")}
                    >
                      Группы
                    </button>
                  </div>
                </div>

                {viewMode === "events" ? (
                  errorsLoading ? (
                    <div className="empty-state compact">Загружаем ошибки...</div>
                  ) : errors.length === 0 ? (
                    <div className="empty-state compact">
                      У этого сервиса пока нет ошибок.
                    </div>
                  ) : (
                    <div className="error-list">
                      {errors.map((event) => (
                        <article className="error-item" key={event.id}>
                          <div className="error-head">
                            <span className={`level level-${event.level.toLowerCase()}`}>
                              {event.level}
                            </span>
                            <time>{formatDate(event.occurredAt)}</time>
                          </div>
                          <p>{event.message}</p>
                          {event.stackTrace ? (
                            <details className="stack-trace">
                              <summary>Stack trace</summary>
                              <pre>{event.stackTrace}</pre>
                            </details>
                          ) : null}
                        </article>
                      ))}
                    </div>
                  )
                ) : errorGroupsLoading ? (
                  <div className="empty-state compact">Загружаем группы...</div>
                ) : errorGroups.length === 0 ? (
                  <div className="empty-state compact">Групп ошибок пока нет.</div>
                ) : (
                  <div className="error-list">
                    {errorGroups.map((group) => (
                      <article className="error-item" key={group.fingerprint}>
                        <div className="error-head">
                          <span className={`level level-${group.level.toLowerCase()}`}>
                            {group.level}
                          </span>
                          <span className="chip">{group.count}×</span>
                          <time>{formatDate(group.lastSeenAt)}</time>
                        </div>
                        <p>{group.sampleMessage}</p>
                        <span className="muted small">
                          fingerprint: {group.fingerprint.slice(0, 12)}… · first:{" "}
                          {formatDate(group.firstSeenAt)}
                        </span>
                      </article>
                    ))}
                  </div>
                )}
              </>
            )}
          </div>

          <form className="card" onSubmit={sendTestError}>
            <div className="card-heading">
              <div>
                <span className="eyebrow">Ingest</span>
                <h2>Тестовая ошибка</h2>
              </div>
            </div>

            {testResult ? <div className="notice">{testResult}</div> : null}

            <div className="form">
              <label className="field">
                <span>X-API-Key</span>
                <input
                  value={testApiKey}
                  onChange={(event) => setTestApiKey(event.target.value)}
                  placeholder="Вставьте API key сервиса"
                  autoComplete="off"
                  required
                />
              </label>

              <label className="field">
                <span>Уровень</span>
                <select
                  value={testLevel}
                  onChange={(event) => setTestLevel(event.target.value as ErrorLevel)}
                >
                  {LEVELS.map((level) => (
                    <option key={level} value={level}>
                      {level}
                    </option>
                  ))}
                </select>
              </label>

              <label className="field">
                <span>Сообщение</span>
                <input
                  value={testMessage}
                  onChange={(event) => setTestMessage(event.target.value)}
                  maxLength={1000}
                  required
                />
              </label>

              <label className="field">
                <span>Stack trace (опционально)</span>
                <textarea
                  value={testStackTrace}
                  onChange={(event) => setTestStackTrace(event.target.value)}
                  rows={3}
                  maxLength={10000}
                  placeholder="java.lang.IllegalStateException: boom"
                />
              </label>

              <button type="submit" className="button primary" disabled={sending}>
                {sending ? "Отправляем..." : "Отправить ошибку"}
              </button>
            </div>
          </form>
        </aside>
      </div>
    </section>
  );
}
