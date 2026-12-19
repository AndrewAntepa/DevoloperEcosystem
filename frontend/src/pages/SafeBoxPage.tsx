import { useCallback, useEffect, useState, type FormEvent } from "react";
import { api } from "../api/client";
import type { Backup, Release } from "../api/types";
import ProjectSelect from "../components/ProjectSelect";
import { useProjects } from "../hooks/useProjects";
import { errorText, formatDate } from "../utils/format";

const CHECKSUM_PATTERN = "[a-fA-F0-9]{64}";
const CHECKSUM_REGEX = /^[a-fA-F0-9]{64}$/;
const MAX_PATCH_NOTE_FIELD = 10000;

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

  const [releaseProjectId, setReleaseProjectId] = useState("");
  const [releaseVersion, setReleaseVersion] = useState("1.0.0");
  const [releaseBackupId, setReleaseBackupId] = useState("");
  const [releaseSummary, setReleaseSummary] = useState("");
  const [releaseNewFeatures, setReleaseNewFeatures] = useState("");
  const [releaseBugFixes, setReleaseBugFixes] = useState("");
  const [releaseKnownIssues, setReleaseKnownIssues] = useState("");
  const [releaseSaving, setReleaseSaving] = useState(false);

  const [editingPatchRelease, setEditingPatchRelease] = useState<Release | null>(null);
  const [patchSummary, setPatchSummary] = useState("");
  const [patchNewFeatures, setPatchNewFeatures] = useState("");
  const [patchBugFixes, setPatchBugFixes] = useState("");
  const [patchKnownIssues, setPatchKnownIssues] = useState("");
  const [patchSaving, setPatchSaving] = useState(false);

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

  async function createRelease(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const version = releaseVersion.trim();
    if (!version) {
      setError("Версия релиза обязательна");
      return;
    }
    if (version.length > 100) {
      setError("Версия не должна превышать 100 символов");
      return;
    }
    const patchFields = [
      releaseSummary,
      releaseNewFeatures,
      releaseBugFixes,
      releaseKnownIssues,
    ];
    if (patchFields.some((field) => field.length > MAX_PATCH_NOTE_FIELD)) {
      setError("Поля PatchNote не должны превышать 10000 символов");
      return;
    }

    setReleaseSaving(true);
    setError(null);

    try {
      await api.post<Release>("/api/v1/safebox/releases", {
        version,
        projectId: releaseProjectId || undefined,
        backupId: releaseBackupId || undefined,
        summary: releaseSummary.trim() || undefined,
        newFeatures: releaseNewFeatures.trim() || undefined,
        bugFixes: releaseBugFixes.trim() || undefined,
        knownIssues: releaseKnownIssues.trim() || undefined,
      });
      setReleaseVersion("1.0.0");
      setReleaseSummary("");
      setReleaseNewFeatures("");
      setReleaseBugFixes("");
      setReleaseKnownIssues("");
      await loadReleases();
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setReleaseSaving(false);
    }
  }

  function startEditPatchNote(release: Release) {
    setEditingPatchRelease(release);
    setPatchSummary(release.summary ?? "");
    setPatchNewFeatures(release.newFeatures ?? "");
    setPatchBugFixes(release.bugFixes ?? "");
    setPatchKnownIssues(release.knownIssues ?? "");
    setError(null);
  }

  function cancelEditPatchNote() {
    setEditingPatchRelease(null);
    setPatchSummary("");
    setPatchNewFeatures("");
    setPatchBugFixes("");
    setPatchKnownIssues("");
  }

  async function savePatchNote(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!editingPatchRelease) {
      return;
    }
    const patchFields = [patchSummary, patchNewFeatures, patchBugFixes, patchKnownIssues];
    if (patchFields.some((field) => field.length > MAX_PATCH_NOTE_FIELD)) {
      setError("Поля PatchNote не должны превышать 10000 символов");
      return;
    }

    setPatchSaving(true);
    setError(null);

    try {
      await api.put<Release>(
        `/api/v1/safebox/releases/${editingPatchRelease.id}/patch-note`,
        {
          summary: patchSummary.trim() || null,
          newFeatures: patchNewFeatures.trim() || null,
          bugFixes: patchBugFixes.trim() || null,
          knownIssues: patchKnownIssues.trim() || null,
        },
      );
      cancelEditPatchNote();
      await loadReleases();
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setPatchSaving(false);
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
          <p className="muted">Резервные копии проектов, релизы и PatchNote.</p>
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
          <form className="card" onSubmit={createRelease}>
            <div className="card-heading">
              <div>
                <span className="eyebrow">Release · PatchNote</span>
                <h2>Новый релиз</h2>
              </div>
            </div>

            <div className="form-grid">
              <label className="field">
                <span>Версия</span>
                <input
                  value={releaseVersion}
                  onChange={(event) => setReleaseVersion(event.target.value)}
                  placeholder="1.0.0"
                  maxLength={100}
                  required
                />
              </label>

              <ProjectSelect
                projects={projects}
                value={releaseProjectId}
                onChange={setReleaseProjectId}
                label="Проект (опционально)"
                emptyLabel="Без проекта"
              />

              <label className="field">
                <span>Бэкап (опционально)</span>
                <select
                  value={releaseBackupId}
                  onChange={(event) => setReleaseBackupId(event.target.value)}
                >
                  <option value="">Без бэкапа</option>
                  {backups.map((backup) => (
                    <option key={backup.id} value={backup.id}>
                      {backup.label}
                    </option>
                  ))}
                </select>
              </label>

              <label className="field full">
                <span>Summary</span>
                <textarea
                  value={releaseSummary}
                  onChange={(event) => setReleaseSummary(event.target.value)}
                  rows={2}
                  maxLength={MAX_PATCH_NOTE_FIELD}
                />
              </label>

              <label className="field full">
                <span>Новые возможности</span>
                <textarea
                  value={releaseNewFeatures}
                  onChange={(event) => setReleaseNewFeatures(event.target.value)}
                  rows={2}
                  maxLength={MAX_PATCH_NOTE_FIELD}
                />
              </label>

              <label className="field full">
                <span>Исправления</span>
                <textarea
                  value={releaseBugFixes}
                  onChange={(event) => setReleaseBugFixes(event.target.value)}
                  rows={2}
                  maxLength={MAX_PATCH_NOTE_FIELD}
                />
              </label>

              <label className="field full">
                <span>Известные проблемы</span>
                <textarea
                  value={releaseKnownIssues}
                  onChange={(event) => setReleaseKnownIssues(event.target.value)}
                  rows={2}
                  maxLength={MAX_PATCH_NOTE_FIELD}
                />
              </label>
            </div>

            <div className="form-actions">
              <button type="submit" className="button primary" disabled={releaseSaving}>
                {releaseSaving ? "Сохраняем..." : "Создать релиз"}
              </button>
            </div>
          </form>

          <div className="card">
            <div className="section-heading">
              <h2>Релизы</h2>
              <span className="counter">{releases.length}</span>
            </div>

            <div className="notice">
              Релизы создаются автоматически после успешного деплоя в AppDock или вручную.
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
                      {release.summary ? <p>{release.summary}</p> : null}
                      {release.newFeatures ? (
                        <p className="small">
                          <strong>Новые возможности:</strong> {release.newFeatures}
                        </p>
                      ) : null}
                      {release.bugFixes ? (
                        <p className="small">
                          <strong>Исправления:</strong> {release.bugFixes}
                        </p>
                      ) : null}
                      {release.knownIssues ? (
                        <p className="small">
                          <strong>Известные проблемы:</strong> {release.knownIssues}
                        </p>
                      ) : null}
                      <div className="card-actions">
                        <button
                          type="button"
                          className="button ghost small"
                          onClick={() => startEditPatchNote(release)}
                        >
                          Редактировать PatchNote
                        </button>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </div>

          {editingPatchRelease ? (
            <form className="card" onSubmit={savePatchNote} aria-label="Редактирование PatchNote">
              <div className="card-heading">
                <div>
                  <span className="eyebrow">PatchNote</span>
                  <h2>v{editingPatchRelease.version}</h2>
                </div>
                <button
                  type="button"
                  className="icon-button"
                  aria-label="Закрыть PatchNote"
                  onClick={cancelEditPatchNote}
                >
                  ×
                </button>
              </div>

              <div className="form">
                <label className="field">
                  <span>Summary</span>
                  <textarea
                    value={patchSummary}
                    onChange={(event) => setPatchSummary(event.target.value)}
                    rows={2}
                    maxLength={MAX_PATCH_NOTE_FIELD}
                  />
                </label>
                <label className="field">
                  <span>Новые возможности</span>
                  <textarea
                    value={patchNewFeatures}
                    onChange={(event) => setPatchNewFeatures(event.target.value)}
                    rows={2}
                    maxLength={MAX_PATCH_NOTE_FIELD}
                  />
                </label>
                <label className="field">
                  <span>Исправления</span>
                  <textarea
                    value={patchBugFixes}
                    onChange={(event) => setPatchBugFixes(event.target.value)}
                    rows={2}
                    maxLength={MAX_PATCH_NOTE_FIELD}
                  />
                </label>
                <label className="field">
                  <span>Известные проблемы</span>
                  <textarea
                    value={patchKnownIssues}
                    onChange={(event) => setPatchKnownIssues(event.target.value)}
                    rows={2}
                    maxLength={MAX_PATCH_NOTE_FIELD}
                  />
                </label>
                <button type="submit" className="button primary" disabled={patchSaving}>
                  {patchSaving ? "Сохраняем..." : "Сохранить PatchNote"}
                </button>
              </div>
            </form>
          ) : null}
        </aside>
      </div>
    </section>
  );
}
