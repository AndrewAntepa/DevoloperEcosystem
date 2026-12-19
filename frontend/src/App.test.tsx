import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import App from "./App";
import { setToken } from "./api/client";

function jsonResponse(body: unknown, status = 200): Response {
  return {
    status,
    ok: status >= 200 && status < 300,
    json: vi.fn().mockResolvedValue(body),
  } as unknown as Response;
}

describe("route protection", () => {
  it("redirects unauthenticated users from protected routes to login", () => {
    render(
      <MemoryRouter initialEntries={["/app/devvault"]}>
        <App />
      </MemoryRouter>,
    );

    expect(screen.getByRole("heading", { name: "Вход" })).toBeInTheDocument();
    expect(screen.queryByRole("navigation", { name: "Модули платформы" })).not.toBeInTheDocument();
  });

  it("renders the authenticated application shell with module navigation", async () => {
    setToken("valid-token");
    const fetchMock = vi.fn((input: RequestInfo | URL) => {
      const url = String(input);
      if (url.includes("/api/v1/core/modules")) {
        return Promise.resolve(
          jsonResponse([
            { name: "devvault", enabled: true },
            { name: "devpulse", enabled: true },
            { name: "appdock", enabled: true },
            { name: "safebox", enabled: true },
          ]),
        );
      }
      if (url.includes("/api/v1/devvault/projects")) {
        return Promise.resolve(jsonResponse([]));
      }
      return Promise.reject(new Error("Unexpected request: " + url));
    });
    vi.stubGlobal("fetch", fetchMock);

    render(
      <MemoryRouter initialEntries={["/app/devvault"]}>
        <App />
      </MemoryRouter>,
    );

    expect(await screen.findByRole("heading", { name: "Проекты" })).toBeInTheDocument();
    expect(screen.getByRole("navigation", { name: "Модули платформы" })).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /DevPulse/ })).toBeInTheDocument();
    await waitFor(() =>
      expect(fetchMock).toHaveBeenCalledWith(
        "/api/v1/core/modules",
        expect.objectContaining({ headers: expect.any(Headers) }),
      ),
    );
  });
});
