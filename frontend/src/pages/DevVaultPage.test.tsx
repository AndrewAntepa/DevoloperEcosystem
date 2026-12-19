import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { setToken } from "../api/client";
import DevVaultPage from "./DevVaultPage";

function jsonResponse(body: unknown, status = 200): Response {
  return {
    status,
    ok: status >= 200 && status < 300,
    json: vi.fn().mockResolvedValue(body),
  } as unknown as Response;
}

const project = {
  id: "project-1",
  ownerId: "owner-1",
  name: "Developer Ecosystem",
  description: "Modular monolith",
  repoUrl: null,
  createdAt: "2026-12-12T00:00:00Z",
  updatedAt: "2026-12-12T00:00:00Z",
};

describe("DevVaultPage notes", () => {
  it("lists, filters, creates, edits and deletes project notes", async () => {
    setToken("valid-token");
    let notes = [
      {
        id: "note-1",
        ownerId: "owner-1",
        projectId: "project-1",
        type: "ADR",
        title: "Use modular monolith",
        content: "Decision content",
        createdAt: "2026-12-12T00:00:00Z",
        updatedAt: "2026-12-12T00:00:00Z",
      },
    ];

    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = String(input);
      const method = init?.method ?? "GET";
      const path = url.split("?")[0];

      if (path === "/api/v1/devvault/projects" && method === "GET") {
        return Promise.resolve(jsonResponse([project]));
      }
      if (path === "/api/v1/devvault/projects/project-1/notes") {
        if (method === "GET") {
          const type = new URL(url, "http://localhost").searchParams.get("type");
          return Promise.resolve(
            jsonResponse(type ? notes.filter((note) => note.type === type) : notes),
          );
        }
        if (method === "POST") {
          const body = JSON.parse(String(init?.body)) as {
            type: string;
            title: string;
            content: string;
          };
          const created = {
            id: "note-2",
            ownerId: "owner-1",
            projectId: "project-1",
            ...body,
            createdAt: "2026-12-13T00:00:00Z",
            updatedAt: "2026-12-13T00:00:00Z",
          };
          notes = [created, ...notes];
          return Promise.resolve(jsonResponse(created, 201));
        }
      }
      if (path.startsWith("/api/v1/devvault/projects/project-1/notes/")) {
        const noteId = path.split("/").pop() ?? "";
        if (method === "PUT") {
          const body = JSON.parse(String(init?.body)) as {
            type: string;
            title: string;
            content: string;
          };
          notes = notes.map((note) =>
            note.id === noteId
              ? { ...note, ...body, updatedAt: "2026-12-14T00:00:00Z" }
              : note,
          );
          return Promise.resolve(jsonResponse(notes.find((note) => note.id === noteId)));
        }
        if (method === "DELETE") {
          notes = notes.filter((note) => note.id !== noteId);
          return Promise.resolve(jsonResponse(undefined, 204));
        }
      }
      return Promise.reject(new Error("Unexpected request: " + method + " " + url));
    });
    vi.stubGlobal("fetch", fetchMock);

    const user = userEvent.setup();
    render(<DevVaultPage />);

    expect(await screen.findByText("Developer Ecosystem")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Заметки" }));
    expect(await screen.findByText("Use modular monolith")).toBeInTheDocument();

    await user.selectOptions(screen.getByLabelText("Фильтр по типу"), "NOTE");
    expect(await screen.findByText("Заметок пока нет.")).toBeInTheDocument();
    expect(screen.queryByText("Use modular monolith")).not.toBeInTheDocument();

    await user.selectOptions(screen.getByLabelText("Фильтр по типу"), "");
    expect(await screen.findByText("Use modular monolith")).toBeInTheDocument();

    await user.selectOptions(screen.getByLabelText("Тип заметки"), "DOC");
    await user.type(screen.getByPlaceholderText("Название заметки"), "API guide");
    await user.type(
      screen.getByPlaceholderText("Текст заметки, документации или ADR"),
      "Documentation content",
    );
    await user.click(screen.getByRole("button", { name: "Создать заметку" }));
    expect(await screen.findByText("API guide")).toBeInTheDocument();

    await user.click(screen.getAllByRole("button", { name: "Изменить заметку" })[0]);
    const titleInput = screen.getByPlaceholderText("Название заметки");
    await user.clear(titleInput);
    await user.type(titleInput, "Updated API guide");
    await user.click(screen.getByRole("button", { name: "Сохранить заметку" }));
    expect(await screen.findByText("Updated API guide")).toBeInTheDocument();

    await user.click(screen.getAllByRole("button", { name: "Удалить заметку" })[0]);
    await waitFor(() =>
      expect(screen.queryByText("Updated API guide")).not.toBeInTheDocument(),
    );
  });
});
