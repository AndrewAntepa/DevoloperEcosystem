import { useCallback, useEffect, useState, type FormEvent } from "react";
import { api } from "../api/client";
import type { Project, ProjectNote, ProjectNoteType, ProjectOverview } from "../api/types";
import { errorText, formatDate } from "../utils/format";

const EMPTY_FORM = { name: "", description: "", repoUrl: "" };
const EMPTY_NOTE_FORM = { type: "NOTE" as ProjectNoteType, title: "", content: "" };
const NOTE_TYPES: ProjectNoteType[] = ["NOTE", "DOC", "ADR"];

type ProjectForm = typeof EMPTY_FORM;
type NoteForm = typeof EMPTY_NOTE_FORM;

export default function DevVaultPage() {
  const [projects, setProjects] = useState<Project[]>([]);
  const [form, setForm] = useState<ProjectForm>(EMPTY_FORM);
  const [editingId, setEditingId] = useState<string | null>(null);
  const [overview, setOverview] = useState<ProjectOverview | null>(null);
  const [overviewLoading, setOverviewLoading] = useState<string | null>(null);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const [notesProject, setNotesProject] = useState<Project | null>(null);
  const [notes, setNotes] = useState<ProjectNote[]>([]);
  const [notesLoading, setNotesLoading] = useState(false);
  const [notesError, setNotesError] = useState<string | null>(null);
  const [noteTypeFilter, setNoteTypeFilter] = useState<ProjectNoteType | "">("");
  const [noteForm, setNoteForm] = useState<NoteForm>(EMPTY_NOTE_FORM);
  const [editingNoteId, setEditingNoteId] = useState<string | null>(null);
  const [noteSaving, setNoteSaving] = useState(false);
  const [noteBusyId, setNoteBusyId] = useState<string | null>(null);

  const loadProjects = useCallback(async () => {
    setLoading(true);
    try {
      const result = await api.get<Project[]>("/api/v1/devvault/projects");
      setProjects(result);
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadProjects();
  }, [loadProjects]);

  const loadNotes = useCallback(
    async (project: Project, typeFilter: ProjectNoteType | "") => {
      setNotesLoading(true);
      setNotesError(null);
      try {
        const query = typeFilter ? `?type=${encodeURIComponent(typeFilter)}` : "";
        setNotes(
          await api.get<ProjectNote[]>(
            `/api/v1/devvault/projects/${project.id}/notes${query}`,
          ),
        );
      } catch (requestError) {
        setNotesError(errorText(requestError));
      } finally {
        setNotesLoading(false);
      }
    },
    [],
  );

  useEffect(() => {
    if (!notesProject) {
      return;
    }
    void loadNotes(notesProject, noteTypeFilter);
  }, [notesProject, noteTypeFilter, loadNotes]);

  function updateField(field: keyof ProjectForm, value: string) {
    setForm((current) => ({ ...current, [field]: value }));
  }

  function startCreate() {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setError(null);
  }

  function startEdit(project: Project) {
    setEditingId(project.id);
    setForm({
      name: project.name,
      description: project.description ?? "",
      repoUrl: project.repoUrl ?? "",
    });
    setOverview(null);
    setError(null);
  }

  async function onSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const name = form.name.trim();
    if (!name) {
      setError("Название проекта обязательно");
      return;
    }
    if (name.length > 255) {
      setError("Название проекта не должно превышать 255 символов");
      return;
    }
    if (form.description.length > 4000) {
      setError("Описание не должно превышать 4000 символов");
      return;
    }
    if (form.repoUrl.length > 2048) {
      setError("URL репозитория не должен превышать 2048 символов");
      return;
    }

    setSaving(true);
    setError(null);

    try {
      const payload = {
        name,
        description: form.description,
        repoUrl: form.repoUrl,
      };

      if (editingId) {
        await api.patch<Project>(`/api/v1/devvault/projects/${editingId}`, payload);
      } else {
        await api.post<Project>("/api/v1/devvault/projects", payload);
      }

      setEditingId(null);
      setForm(EMPTY_FORM);
      setOverview(null);
      await loadProjects();
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setSaving(false);
    }
  }

  async function removeProject(project: Project) {
    if (!window.confirm(`Удалить проект «${project.name}»?`)) {
      return;
    }

    setBusyId(project.id);
    setError(null);

    try {
      await api.delete(`/api/v1/devvault/projects/${project.id}`);
      if (overview?.project.id === project.id) {
        setOverview(null);
      }
      if (notesProject?.id === project.id) {
        setNotesProject(null);
        setNotes([]);
      }
      await loadProjects();
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setBusyId(null);
    }
  }

  async function showOverview(project: Project) {
    setOverviewLoading(project.id);
    setError(null);

    try {
      const result = await api.get<ProjectOverview>(
        `/api/v1/devvault/projects/${project.id}/overview`,
      );
      setOverview(result);
    } catch (requestError) {
      setError(errorText(requestError));
    } finally {
      setOverviewLoading(null);
    }
  }

  function openNotes(project: Project) {
    setNotesProject(project);
    setNoteTypeFilter("");
    setEditingNoteId(null);
    setNoteForm(EMPTY_NOTE_FORM);
    setNotesError(null);
  }

  function updateNoteField(field: "title" | "content" | "type", value: string) {
    setNoteForm((current) => ({ ...current, [field]: value }));
  }

  function startEditNote(note: ProjectNote) {
    setEditingNoteId(note.id);
    setNoteForm({ type: note.type, title: note.title, content: note.content });
    setNotesError(null);
  }

  function cancelEditNote() {
    setEditingNoteId(null);
    setNoteForm(EMPTY_NOTE_FORM);
  }

  async function submitNote(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!notesProject) {
      return;
    }
    const title = noteForm.title.trim();
    const content = noteForm.content.trim();
    if (!title) {
      setNotesError("Заголовок заметки обязателен");
      return;
    }
    if (title.length > 255) {
      setNotesError("Заголовок заметки не должен превышать 255 символов");
      return;
    }
    if (!content) {
      setNotesError("Содержимое заметки обязательно");
      return;
    }

    setNoteSaving(true);
    setNotesError(null);
    try {
      const payload = { type: noteForm.type, title, content };
      if (editingNoteId) {
        await api.put<ProjectNote>(
          `/api/v1/devvault/projects/${notesProject.id}/notes/${editingNoteId}`,
          payload,
        );
      } else {
        await api.post<ProjectNote>(
          `/api/v1/devvault/projects/${notesProject.id}/notes`,
          payload,
        );
      }
      cancelEditNote();
      await loadNotes(notesProject, noteTypeFilter);
    } catch (requestError) {
      setNotesError(errorText(requestError));
    } finally {
      setNoteSaving(false);
    }
  }

  async function removeNote(note: ProjectNote) {
    if (!notesProject) {
      return;
    }
    setNoteBusyId(note.id);
    setNotesError(null);
    try {
      await api.delete(`/api/v1/devvault/projects/${notesProject.id}/notes/${note.id}`);
      if (editingNoteId === note.id) {
        cancelEditNote();
      }
      await loadNotes(notesProject, noteTypeFilter);
    } catch (requestError) {
      setNotesError(errorText(requestError));
    } finally {
      setNoteBusyId(null);
    }
  }

  const editing = editingId !== null;

  return (
    <section className="page">
      <header className="page-header">
        <div>
          <span className="eyebrow">DevVault</span>
          <h1>Проекты</h1>
          <p className="muted">Хранилище проектов, заметок и связанных сервисов.</p>
        </div>
        <button type="button" className="button ghost" onClick={startCreate}>
          Новый проект
        </button>
      </header>

      {error ? <div className="alert">{error}</div> : null}

      <div className="devvault-layout">
        <div className="devvault-main">
          <form className="card project-form" onSubmit={onSubmit}>
            <div className="card-heading">
              <div>
                <span className="eyebrow">{editing ? "Изменение" : "Создание"}</span>
                <h2>{editing ? "Редактировать проект" : "Новый проект"}</h2>
              </div>
              {editing ? (
                <button type="button" className="button ghost small" onClick={startCreate}>
                  Отмена
                </button>
              ) : null}
            </div>

            <div className="form-grid">
              <label className="field">
                <span>Название</span>
                <input
                  value={form.name}
                  onChange={(event) => updateField("name", event.target.value)}
                  placeholder="Developer Ecosystem"
                  maxLength={255}
                  required
                />
              </label>

              <label className="field">
                <span>Репозиторий</span>
                <input
                  value={form.repoUrl}
                  onChange={(event) => updateField("repoUrl", event.target.value)}
                  placeholder="https://github.com/..."
                  maxLength={2048}
                />
              </label>

              <label className="field full">
                <span>Описание</span>
                <textarea
                  value={form.description}
                  onChange={(event) => updateField("description", event.target.value)}
                  placeholder="Коротко о проекте"
                  rows={3}
                  maxLength={4000}
                />
              </label>
            </div>

            <div className="form-actions">
              <button type="submit" className="button primary" disabled={saving}>
                {saving ? "Сохраняем..." : editing ? "Сохранить" : "Создать"}
              </button>
            </div>
          </form>

          <div className="project-section">
            <div className="section-heading">
              <h2>Мои проекты</h2>
              <span className="counter">{projects.length}</span>
            </div>

            {loading ? (
              <div className="empty-state">Загружаем проекты...</div>
            ) : projects.length === 0 ? (
              <div className="empty-state">
                Пока нет проектов. Создайте первый — он появится здесь.
              </div>
            ) : (
              <div className="project-grid">
                {projects.map((project) => (
                  <article className="project-card" key={project.id}>
                    <div className="project-card-head">
                      <h3>{project.name}</h3>
                      <span className="project-date">{formatDate(project.updatedAt)}</span>
                    </div>

                    <p className="project-description">
                      {project.description || "Без описания"}
                    </p>

                    {project.repoUrl ? (
                      <a
                        className="repo-link"
                        href={project.repoUrl}
                        target="_blank"
                        rel="noreferrer"
                      >
                        {project.repoUrl.replace(/^https?:\/\//, "")}
                      </a>
                    ) : (
                      <span className="muted small">Репозиторий не указан</span>
                    )}

                    <div className="card-actions">
                      <button
                        type="button"
                        className="button ghost small"
                        onClick={() => void showOverview(project)}
                        disabled={overviewLoading === project.id}
                      >
                        {overviewLoading === project.id ? "Загрузка..." : "Overview"}
                      </button>
                      <button
                        type="button"
                        className="button ghost small"
                        onClick={() => openNotes(project)}
                      >
                        Заметки
                      </button>
                      <button
                        type="button"
                        className="button ghost small"
                        onClick={() => startEdit(project)}
                      >
                        Изменить
                      </button>
                      <button
                        type="button"
                        className="button danger small"
                        onClick={() => void removeProject(project)}
                        disabled={busyId === project.id}
                      >
                        {busyId === project.id ? "Удаляем..." : "Удалить"}
                      </button>
                    </div>
                  </article>
                ))}
              </div>
            )}
          </div>
        </div>

        <aside className="overview-panel">
          {overview ? (
            <div className="overview-card">
              <div className="card-heading">
                <div>
                  <span className="eyebrow">Overview</span>
                  <h2>{overview.project.name}</h2>
                </div>
                <button
                  type="button"
                  className="icon-button"
                  aria-label="Закрыть overview"
                  onClick={() => setOverview(null)}
                >
                  ×
                </button>
              </div>

              <p className="muted">
                {overview.project.description || "Описание проекта пока не заполнено."}
              </p>

              {overview.project.repoUrl ? (
                <a
                  className="repo-link"
                  href={overview.project.repoUrl}
                  target="_blank"
                  rel="noreferrer"
                >
                  {overview.project.repoUrl}
                </a>
              ) : null}

              {overview.monitoring ? (
                <div className="metrics">
                  <div className="metric">
                    <strong>{overview.monitoring.serviceCount}</strong>
                    <span>сервисов</span>
                  </div>
                  <div className="metric">
                    <strong>{overview.monitoring.errorCount}</strong>
                    <span>ошибок</span>
                  </div>
                </div>
              ) : (
                <div className="notice">
                  Мониторинг недоступен: DevPulse отключён или для проекта ещё нет сервисов.
                </div>
              )}

              <dl className="meta-list">
                <div>
                  <dt>Создан</dt>
                  <dd>{formatDate(overview.project.createdAt)}</dd>
                </div>
                <div>
                  <dt>Обновлён</dt>
                  <dd>{formatDate(overview.project.updatedAt)}</dd>
                </div>
              </dl>
            </div>
          ) : (
            <div className="overview-placeholder">
              <span className="placeholder-icon">◎</span>
              <h2>Overview</h2>
              <p className="muted">
                Выберите проект и нажмите Overview, чтобы увидеть карточку и сводку
                мониторинга.
              </p>
            </div>
          )}
        </aside>
      </div>

      {notesProject ? (
        <section className="card project-notes" aria-label="Заметки проекта">
          <div className="card-heading">
            <div>
              <span className="eyebrow">Notes · Docs · ADR</span>
              <h2>{notesProject.name}</h2>
            </div>
            <button
              type="button"
              className="icon-button"
              aria-label="Закрыть заметки"
              onClick={() => setNotesProject(null)}
            >
              ×
            </button>
          </div>

          {notesError ? <div className="alert">{notesError}</div> : null}

          <div className="form-grid">
            <label className="field">
              <span>Фильтр по типу</span>
              <select
                aria-label="Фильтр по типу"
                value={noteTypeFilter}
                onChange={(event) => {
                  setNoteTypeFilter(event.target.value as ProjectNoteType | "");
                  cancelEditNote();
                }}
              >
                <option value="">Все типы</option>
                {NOTE_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {type}
                  </option>
                ))}
              </select>
            </label>
          </div>

          <form className="form" onSubmit={submitNote}>
            <div className="form-grid">
              <label className="field">
                <span>Тип</span>
                <select
                  aria-label="Тип заметки"
                  value={noteForm.type}
                  onChange={(event) => updateNoteField("type", event.target.value)}
                >
                  {NOTE_TYPES.map((type) => (
                    <option key={type} value={type}>
                      {type}
                    </option>
                  ))}
                </select>
              </label>

              <label className="field">
                <span>Заголовок</span>
                <input
                  value={noteForm.title}
                  onChange={(event) => updateNoteField("title", event.target.value)}
                  placeholder="Название заметки"
                  maxLength={255}
                  required
                />
              </label>

              <label className="field full">
                <span>Содержимое</span>
                <textarea
                  value={noteForm.content}
                  onChange={(event) => updateNoteField("content", event.target.value)}
                  placeholder="Текст заметки, документации или ADR"
                  rows={4}
                  required
                />
              </label>
            </div>

            <div className="form-actions">
              <button type="submit" className="button primary" disabled={noteSaving}>
                {noteSaving
                  ? "Сохраняем..."
                  : editingNoteId
                    ? "Сохранить заметку"
                    : "Создать заметку"}
              </button>
              {editingNoteId ? (
                <button type="button" className="button ghost" onClick={cancelEditNote}>
                  Отмена
                </button>
              ) : null}
            </div>
          </form>

          {notesLoading ? (
            <div className="empty-state compact">Загружаем заметки...</div>
          ) : notes.length === 0 ? (
            <div className="empty-state compact">Заметок пока нет.</div>
          ) : (
            <div className="entity-list">
              {notes.map((note) => (
                <article className="entity-row" key={note.id}>
                  <div className="entity-main">
                    <div className="entity-title">
                      <strong>{note.title}</strong>
                      <span className="chip">{note.type}</span>
                    </div>
                    <span className="muted small">{formatDate(note.updatedAt)}</span>
                    <p>{note.content}</p>
                  </div>
                  <div className="card-actions">
                    <button
                      type="button"
                      className="button ghost small"
                      onClick={() => startEditNote(note)}
                    >
                      Изменить заметку
                    </button>
                    <button
                      type="button"
                      className="button danger small"
                      onClick={() => void removeNote(note)}
                      disabled={noteBusyId === note.id}
                    >
                      {noteBusyId === note.id ? "Удаляем..." : "Удалить заметку"}
                    </button>
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>
      ) : null}
    </section>
  );
}
