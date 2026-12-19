import { useCallback, useEffect, useState, type FormEvent } from "react";
import { api } from "../api/client";
import type { Backup, Release } from "../api/types";
import ProjectSelect from "../components/ProjectSelect";
import { useProjects } from "../hooks/useProjects";
import { errorText, formatDate } from "../utils/format";

const CHECKSUM_PATTERN = "[a-fA-F0-9]{64}";
const CHECKSUM_REGEX = /^[a-fA-F0-9]{64}$/;

export default function SafeBoxPage() {
  const { projects, error: projectsError } = useProjects();
  const [backups, setBackups] = useState<Backup[]>([]);
  const [releases, setReleases] = useState<Release[]>([]);
  const [backupsLoading, setBackupsLoading] = useState(true);
  const [releasesLoading, setReleasesLoading] = useState(true);
  const [projectFilter, setProjectFilter] = useState("");
  const [backupProjectId, setBackupProjectId] = useState("");
  const [label, setLabel] = useState("");
  const [storagePath, setStoragePath] = useState("");
  const [checksum, setChecksum] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const loadBackups = useCallback(async () => {
    setBackupsLoading(true);
    try {
      const query = projectFilter
        ? `?projectId=${encodeURIComponent(projectFilter)}`
        : "";
      setBackups(await api.get<Backup[]>(`/api/v1/safebox/backups${query}`));
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setBackupsLoading(false);
    }
  }, [projectFilter]);

  const loadReleases = useCallback(async () => {
    setReleasesLoading(true);
    try {
      const query = projectFilter
        ? `?projectId=${encodeURIComponent(projectFilter)}`
        : "";
      setReleases(await api.get<Release[]>(`/api/v1/safebox/releases${query}`));
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setReleasesLoading(false);
    }
  }, [projectFilter]);

  useEffect(() => {
    void loadBackups();
  }, [loadBackups]);

  useEffect(() => {
    void loadReleases();
  }, [loadReleases]);

  async function createBackup(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!label.trim() || !storagePath.trim() || !checksum.trim()) {
      setError("Заполните label, storage path и checksum");
      return;
    }
    if (label.trim().length > 255) {
      setError("Label не должен превышать 255 символов");
      return;
    }
    if (storagePath.trim().length > 1024) {
      setError("Storage path не должен превышать 1024 символа");
      return;
    }
    if (!CHECKSUM_REGEX.test(checksum.trim())) {
      setError("Checksum должен быть 64-символьной SHA-256 hex-строкой");
      return;
    }

    setSaving(true);
    setError(null);

    try {
      await api.post<Backup>("/api/v1/safebox/backups", {
        projectId: backupProjectId || undefined,
        label: label.trim(),
        storagePath: storagePath.trim(),
        checksumSha256: checksum.trim(),
      });
      setLabel("");
      setStoragePath("");
      setChecksum("");
      await loadBackups();
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setSaving(false);
    }
  }

  function projectLabel(projectId: string | null): string {
    if (!projectId) {
      return "Без проекта";
    }
    return projects.find((project) => project.id === projectId)?.name ?? "Проект";
  }

  function shortId(value: string | null): string {
    return value ? value.slice(0, 8) : "—";
  }

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <span className="eyebrow">SafeBox</span>
          <h1>Бэкапы и релизы</h1>
          <p className="muted">Резервные копии проектов и история автоматических релизов.</p>
        </div>
      </header>

      {projectsError ? <div className="alert">{projectsError}</div> : null}
      {error ? <div className="alert">{error}</div> : null}

      <div className="card toolbar-card">
        <ProjectSelect
          projects={projects}
          value={projectFilter}
          onChange={setProjectFilter}
          label="Фильтр по проекту"
        />
        <button
          type="button"
          className="button ghost small"
          onClick={() => {
            void loadBackups();
            void loadReleases();
          }}
        >
          Обновить
        </button>
      </div>

      <div className="module-layout">
        <div className="stack">
          <form className="card" onSubmit={createBackup}>
            <div className="card-heading">
              <div>
                <span className="eyebrow">Backup</span>
                <h2>Новый бэкап</h2>
              </div>
            </div>

            <div className="form-grid">
              <label className="field">
                <span>Label</span>
                <input
                  value={label}
                  onChange={(event) => setLabel(event.target.value)}
                  placeholder="Nightly backup"
                  maxLength={255}
                  required
                />
              </label>

              <ProjectSelect
                projects={projects}
                value={backupProjectId}
                onChange={setBackupProjectId}
                label="Проект (опционально)"
                emptyLabel="Без проекта"
              />

              <label className="field full">
                <span>Storage path</span>
                <input
                  value={storagePath}
                  onChange={(event) => setStoragePath(event.target.value)}
                  placeholder="/backups/nightly.tar.gz"
                  maxLength={1024}
                  required
                />
              </label>

              <label className="field full">
                <span>SHA-256 checksum</span>
                <input
                  value={checksum}
                  onChange={(event) => setChecksum(event.target.value)}
                  pattern={CHECKSUM_PATTERN}
                  title="64 символа SHA-256 в hex"
                  placeholder="64 hex символа"
                  maxLength={64}
                  required
                />
              </label>
            </div>

            <div className="form-actions">
              <button type="submit" className="button primary" disabled={saving}>
                {saving ? "Сохраняем..." : "Создать бэкап"}
              </button>
            </div>
          </form>

          <div className="card">
            <div className="section-heading">
              <h2>Бэкапы</h2>
              <span className="counter">{backups.length}</span>
            </div>

            {backupsLoading ? (
              <div className="empty-state compact">Загружаем бэкапы...</div>
            ) : backups.length === 0 ? (
              <div className="empty-state compact">Бэкапов пока нет.</div>
            ) : (
              <div className="entity-list">
                {backups.map((backup) => (
                  <article className="entity-row" key={backup.id}>
                    <div className="entity-main">
                      <div className="entity-title">
                        <strong>{backup.label}</strong>
                        <span className="chip">{projectLabel(backup.projectId)}</span>
                      </div>
                      <span className="muted small">
                        {backup.storagePath} · {formatDate(backup.createdAt)}
                      </span>
                      <code className="checksum">{backup.checksumSha256}</code>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </div>
        </div>

        <aside className="stack">
          <div className="card">
            <div className="section-heading">
              <h2>Релизы</h2>
              <span className="counter">{releases.length}</span>
            </div>

            <div className="notice">
              Релизы создаются автоматически после успешного деплоя в AppDock.
            </div>

            {releasesLoading ? (
              <div className="empty-state compact">Загружаем релизы...</div>
            ) : releases.length === 0 ? (
              <div className="empty-state compact">Релизов пока нет.</div>
            ) : (
              <div className="entity-list">
                {releases.map((release) => (
                  <article className="entity-row" key={release.id}>
                    <div className="entity-main">
                      <div className="entity-title">
                        <strong>v{release.version}</strong>
                        <span className="chip">{projectLabel(release.projectId)}</span>
                      </div>
                      <span className="muted small">
                        deployment: {shortId(release.deploymentId)} · backup:{" "}
                        {shortId(release.backupId)} · {formatDate(release.releasedAt)}
                      </span>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </div>
        </aside>
      </div>
    </section>
  );
}
