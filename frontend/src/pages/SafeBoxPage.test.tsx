import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { setToken } from "../api/client";
import type { Release } from "../api/types";
import SafeBoxPage from "./SafeBoxPage";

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
  description: null,
  repoUrl: null,
  createdAt: "2026-12-12T00:00:00Z",
  updatedAt: "2026-12-12T00:00:00Z",
};

const backup = {
  id: "backup-1",
  ownerId: "owner-1",
  projectId: "project-1",
  label: "Nightly backup",
  storagePath: "/backups/nightly.tar.gz",
  checksumSha256: "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08",
  createdAt: "2026-12-12T00:00:00Z",
};

describe("SafeBoxPage releases and PatchNote", () => {
  it("edits PatchNote and creates a manual release", async () => {
    setToken("valid-token");
    let releases: Release[] = [
      {
        id: "release-1",
        ownerId: "owner-1",
        projectId: "project-1",
        deploymentId: "deployment-1",
        version: "1.0.0",
        backupId: null,
        summary: null,
        newFeatures: null,
        bugFixes: null,
        knownIssues: null,
        releasedAt: "2026-12-12T00:00:00Z",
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
      if (path === "/api/v1/safebox/backups" && method === "GET") {
        return Promise.resolve(jsonResponse([backup]));
      }
      if (path === "/api/v1/safebox/releases" && method === "GET") {
        return Promise.resolve(jsonResponse(releases));
      }
      if (path === "/api/v1/safebox/releases" && method === "POST") {
        const body = JSON.parse(String(init?.body)) as {
          version: string;
          projectId?: string;
          backupId?: string;
          summary?: string;
          newFeatures?: string;
          bugFixes?: string;
          knownIssues?: string;
        };
        const created = {
          id: "release-2",
          ownerId: "owner-1",
          projectId: body.projectId ?? null,
          deploymentId: null,
          version: body.version,
          backupId: body.backupId ?? null,
          summary: body.summary ?? null,
          newFeatures: body.newFeatures ?? null,
          bugFixes: body.bugFixes ?? null,
          knownIssues: body.knownIssues ?? null,
          releasedAt: "2026-12-13T00:00:00Z",
          updatedAt: "2026-12-13T00:00:00Z",
        };
        releases = [created, ...releases];
        return Promise.resolve(jsonResponse(created, 201));
      }
      if (path === "/api/v1/safebox/releases/release-1/patch-note" && method === "PUT") {
        const body = JSON.parse(String(init?.body)) as {
          summary: string | null;
          newFeatures: string | null;
          bugFixes: string | null;
          knownIssues: string | null;
        };
        releases = releases.map((release) =>
          release.id === "release-1"
            ? { ...release, ...body, updatedAt: "2026-12-14T00:00:00Z" }
            : release,
        );
        return Promise.resolve(
          jsonResponse(releases.find((release) => release.id === "release-1")),
        );
      }
      return Promise.reject(new Error("Unexpected request: " + method + " " + url));
    });
    vi.stubGlobal("fetch", fetchMock);

    const user = userEvent.setup();
    render(<SafeBoxPage />);

    expect(await screen.findByText("v1.0.0")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Редактировать PatchNote" }));
    const patchForm = screen.getByRole("form", { name: "Редактирование PatchNote" });
    await user.type(within(patchForm).getByLabelText("Summary"), "Patched summary");
    await user.type(within(patchForm).getByLabelText("Новые возможности"), "Feature A");
    await user.type(within(patchForm).getByLabelText("Исправления"), "Fix B");
    await user.type(within(patchForm).getByLabelText("Известные проблемы"), "Issue C");
    await user.click(within(patchForm).getByRole("button", { name: "Сохранить PatchNote" }));

    expect(await screen.findByText("Patched summary")).toBeInTheDocument();
    expect(screen.getByText(/Feature A/)).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith(
      "/api/v1/safebox/releases/release-1/patch-note",
      expect.objectContaining({ method: "PUT" }),
    );

    const releaseForm = screen
      .getByRole("heading", { name: "Новый релиз" })
      .closest("form");
    expect(releaseForm).not.toBeNull();
    const versionInput = within(releaseForm as HTMLFormElement).getByLabelText("Версия");
    await user.clear(versionInput);
    await user.type(versionInput, "2.0.0");
    await user.type(
      within(releaseForm as HTMLFormElement).getByLabelText("Summary"),
      "Fresh release summary",
    );
    await user.type(
      within(releaseForm as HTMLFormElement).getByLabelText("Новые возможности"),
      "New UI",
    );
    await user.click(
      within(releaseForm as HTMLFormElement).getByRole("button", { name: "Создать релиз" }),
    );

    expect(await screen.findByText("v2.0.0")).toBeInTheDocument();
    expect(screen.getByText("Fresh release summary")).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith(
      "/api/v1/safebox/releases",
      expect.objectContaining({ method: "POST" }),
    );
  });
});
