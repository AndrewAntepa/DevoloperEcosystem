import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { setToken } from "../api/client";
import DevPulsePage from "./DevPulsePage";

function jsonResponse(body: unknown, status = 200): Response {
  return {
    status,
    ok: status >= 200 && status < 300,
    json: vi.fn().mockResolvedValue(body),
  } as unknown as Response;
}

const service = {
  id: "service-1",
  ownerId: "owner-1",
  projectId: null,
  name: "Production API",
  createdAt: "2026-12-12T00:00:00Z",
};

describe("DevPulsePage", () => {
  it("loads services and errors, rotates and revokes an API key", async () => {
    setToken("valid-token");
    const fetchMock = vi.fn((input: RequestInfo | URL, init?: RequestInit) => {
      const url = String(input);
      const method = init?.method ?? "GET";

      if (url.startsWith("/api/v1/devvault/projects")) {
        return Promise.resolve(jsonResponse([]));
      }
      if (url.startsWith("/api/v1/devpulse/services/service-1/errors")) {
        return Promise.resolve(
          jsonResponse([
            {
              id: "error-1",
              serviceId: "service-1",
              level: "ERROR",
              message: "Boom from test",
              stackTrace: null,
              fingerprint: "a".repeat(64),
              occurredAt: "2026-12-12T00:00:00Z",
            },
          ]),
        );
      }
      if (url === "/api/v1/devpulse/services/service-1/error-groups") {
        return Promise.resolve(
          jsonResponse([
            {
              fingerprint: "a".repeat(64),
              level: "ERROR",
              sampleMessage: "Grouped boom",
              count: 2,
              firstSeenAt: "2026-12-12T00:00:00Z",
              lastSeenAt: "2026-12-13T00:00:00Z",
            },
          ]),
        );
      }
      if (url === "/api/v1/devpulse/services/service-1/stats") {
        return Promise.resolve(
          jsonResponse({
            countsByLevel: { ERROR: 2, WARN: 1 },
            totalErrors: 3,
            uniqueGroups: 1,
          }),
        );
      }
      if (url === "/api/v1/devpulse/services" && method === "GET") {
        return Promise.resolve(jsonResponse([service]));
      }
      if (url === "/api/v1/devpulse/services/service-1/rotate-key" && method === "POST") {
        return Promise.resolve(
          jsonResponse({
            ...service,
            apiKey: "new-api-key-value",
          }),
        );
      }
      if (url === "/api/v1/devpulse/services/service-1/revoke-key" && method === "POST") {
        return Promise.resolve(jsonResponse(undefined, 204));
      }
      return Promise.reject(new Error("Unexpected request: " + method + " " + url));
    });
    vi.stubGlobal("fetch", fetchMock);

    const user = userEvent.setup();
    render(<DevPulsePage />);

    expect(await screen.findByText("Production API")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Ошибки" }));
    expect(await screen.findByText("Boom from test")).toBeInTheDocument();
    expect(await screen.findByText("ERROR: 2")).toBeInTheDocument();
    expect(screen.getByText("WARN: 1")).toBeInTheDocument();

    await user.selectOptions(screen.getByLabelText("Фильтр по уровню"), "ERROR");
    await waitFor(() =>
      expect(fetchMock).toHaveBeenCalledWith(
        "/api/v1/devpulse/services/service-1/errors?level=ERROR",
        expect.any(Object),
      ),
    );

    await user.click(screen.getByRole("button", { name: "Группы" }));
    expect(await screen.findByText("Grouped boom")).toBeInTheDocument();
    expect(screen.getByText("2×")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "События" }));
    expect(await screen.findByText("Boom from test")).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Ротировать ключ" }));
    expect(await screen.findByText("new-api-key-value")).toBeInTheDocument();
    expect(screen.getByText(/Ключ ротирован/)).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: "Отозвать ключ" }));
    expect(await screen.findByText(/Ключ отозван/)).toBeInTheDocument();
    expect(screen.queryByText("new-api-key-value")).not.toBeInTheDocument();

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        "/api/v1/devpulse/services/service-1/rotate-key",
        expect.objectContaining({ method: "POST" }),
      );
      expect(fetchMock).toHaveBeenCalledWith(
        "/api/v1/devpulse/services/service-1/revoke-key",
        expect.objectContaining({ method: "POST" }),
      );
    });
  });

  it("validates the create-service form without calling the API", async () => {
    setToken("valid-token");
    const fetchMock = vi.fn((input: RequestInfo | URL, _init?: RequestInit) => {
      const url = String(input);
      if (url.startsWith("/api/v1/devvault/projects")) {
        return Promise.resolve(jsonResponse([]));
      }
      if (url.startsWith("/api/v1/devpulse/services")) {
        return Promise.resolve(jsonResponse([]));
      }
      return Promise.reject(new Error("Unexpected request: " + url));
    });
    vi.stubGlobal("fetch", fetchMock);

    const user = userEvent.setup();
    render(<DevPulsePage />);
    await screen.findByText(/Сервисов пока нет/);

    const nameInput = screen.getByPlaceholderText("Production API");
    await user.type(nameInput, "   ");
    await user.click(screen.getByRole("button", { name: "Создать сервис" }));

    expect(await screen.findByText("Название сервиса обязательно")).toBeInTheDocument();
    expect(
      fetchMock.mock.calls.some(
        ([url, init]) =>
          String(url) === "/api/v1/devpulse/services" &&
          (init as RequestInit | undefined)?.method === "POST",
      ),
    ).toBe(false);
  });
});
