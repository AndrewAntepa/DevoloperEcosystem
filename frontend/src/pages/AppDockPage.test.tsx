import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { setToken } from "../api/client";
import type { Deployment } from "../api/types";
import AppDockPage from "./AppDockPage";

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

const server = {
  id: "server-1",
  ownerId: "owner-1",
  name: "Production",
  host: "prod.example.com",
  environment: "PROD",
  createdAt: "2026-12-12T00:00:00Z",
};

describe("AppDockPage deployment logs", () => {
  it("shows collapsible deployment log and sends optional logOutput", async () => {
    setToken("valid-token");
    let deployments: Deployment[] = [
      {
        id: "deployment-1",
        ownerId: "owner-1",
        serverId: "server-1",
        projectId: "project-1",
        version: "1.0.0",
        status: "SUCCESS",
        deployedAt: "2026-12-12T00:00:00Z",
        logOutput: "Existing deployment log",
        previousDeploymentId: null,
      },
    ];

    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = String(input);
      const method = init?.method ?? "GET";
      const path = url.split("?")[0];

      if (path === "/api/v1/devvault/projects" && method === "GET") {
        return Promise.resolve(jsonResponse([project]));
      }
      if (path === "/api/v1/appdock/servers" && method === "GET") {
        return Promise.resolve(jsonResponse([server]));
      }
      if (path === "/api/v1/appdock/deployments" && method === "GET") {
        return Promise.resolve(jsonResponse(deployments));
      }
      if (path === "/api/v1/appdock/deployments" && method === "POST") {
        const body = JSON.parse(String(init?.body)) as {
          serverId: string;
          projectId?: string;
          version: string;
          status: Deployment["status"];
          logOutput?: string;
        };
        const created: Deployment = {
          id: "deployment-2",
          ownerId: "owner-1",
          serverId: body.serverId,
          projectId: body.projectId ?? null,
          version: body.version,
          status: body.status,
          deployedAt: "2026-12-13T00:00:00Z",
          logOutput: body.logOutput ?? null,
          previousDeploymentId: null,
        };
        deployments = [created, ...deployments];
        return Promise.resolve(jsonResponse(created, 201));
      }
      return Promise.reject(new Error("Unexpected request: " + method + " " + url));
    });
    vi.stubGlobal("fetch", fetchMock);

    const user = userEvent.setup();
    render(<AppDockPage />);

    expect(await screen.findByText("v1.0.0")).toBeInTheDocument();
    expect(screen.getByText("Existing deployment log")).toBeInTheDocument();

    const form = screen
      .getByRole("heading", { name: "Зарегистрировать деплой" })
      .closest("form");
    expect(form).not.toBeNull();
    const scope = within(form as HTMLFormElement);
    await user.selectOptions(scope.getByLabelText("Сервер"), "server-1");
    const versionInput = scope.getByPlaceholderText("1.0.0");
    await user.clear(versionInput);
    await user.type(versionInput, "2.0.0");
    await user.type(
      scope.getByLabelText("Лог деплоя (опционально)"),
      "Build succeeded\nUploaded artifacts",
    );
    await user.click(scope.getByRole("button", { name: "Зарегистрировать" }));

    expect(await screen.findByText("v2.0.0")).toBeInTheDocument();
    expect(screen.getByText(/Build succeeded/)).toBeInTheDocument();
    expect(fetchMock).toHaveBeenCalledWith(
      "/api/v1/appdock/deployments",
      expect.objectContaining({ method: "POST" }),
    );
  });
});
