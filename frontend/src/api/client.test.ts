import { afterEach, describe, expect, it, vi } from "vitest";
import { ApiError, api, clearToken, getToken, isAuthenticated, setToken } from "./client";

function mockResponse(status: number, body?: unknown): Response {
  return {
    status,
    ok: status >= 200 && status < 300,
    json: vi.fn().mockResolvedValue(body),
  } as unknown as Response;
}

describe("api client", () => {
  afterEach(() => {
    clearToken();
    window.history.replaceState({}, "", "/");
  });

  it("adds the Bearer token from localStorage to requests", async () => {
    setToken("token-123");
    const fetchMock = vi.fn().mockResolvedValue(mockResponse(200, { ok: true }));
    vi.stubGlobal("fetch", fetchMock);

    const result = await api.get<{ ok: boolean }>("/api/v1/devvault/projects");

    expect(result).toEqual({ ok: true });
    expect(isAuthenticated()).toBe(true);
    const [path, init] = fetchMock.mock.calls[0] as [string, RequestInit];
    expect(path).toBe("/api/v1/devvault/projects");
    const headers = new Headers(init.headers);
    expect(headers.get("Authorization")).toBe("Bearer token-123");
  });

  it("clears the token and throws ApiError on 401 session expiration", async () => {
    setToken("expired-token");
    window.history.replaceState({}, "", "/login");
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(mockResponse(401, {})));

    await expect(api.get("/api/v1/devvault/projects")).rejects.toMatchObject({
      name: "ApiError",
      status: 401,
    });
    expect(getToken()).toBeNull();
    expect(isAuthenticated()).toBe(false);
  });

  it("does not clear the user session when an API-key request returns 401", async () => {
    setToken("valid-token");
    const fetchMock = vi.fn().mockResolvedValue(
      mockResponse(401, { title: "Invalid API key", detail: "Invalid API key" }),
    );
    vi.stubGlobal("fetch", fetchMock);

    await expect(
      api.post(
        "/api/v1/devpulse/ingest/errors",
        { level: "ERROR", message: "boom" },
        { "X-API-Key": "wrong-key" },
      ),
    ).rejects.toMatchObject({
      name: "ApiError",
      status: 401,
      message: "Invalid API key",
    });
    expect(getToken()).toBe("valid-token");
  });

  it("exposes ProblemDetail fields for failed requests", async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      mockResponse(400, {
        title: "Validation failed",
        status: 400,
        detail: "Request validation failed",
        errors: { name: "name must not be blank" },
      }),
    );
    vi.stubGlobal("fetch", fetchMock);

    try {
      await api.post("/api/v1/devvault/projects", { name: "" });
      expect.fail("Expected request to fail");
    } catch (error) {
      expect(error).toBeInstanceOf(ApiError);
      const apiError = error as ApiError;
      expect(apiError.status).toBe(400);
      expect(apiError.message).toBe("Request validation failed");
      expect(apiError.problem?.title).toBe("Validation failed");
      expect(apiError.problem?.errors?.name).toBe("name must not be blank");
    }
  });

  it("falls back to a status-based message for non-JSON errors and handles 204", async () => {
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(mockResponse(503)));

    await expect(api.get("/api/v1/core/modules")).rejects.toMatchObject({
      status: 503,
      message: "Ошибка запроса (503)",
    });

    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(mockResponse(204)));
    await expect(api.delete("/api/v1/safebox/backups/1")).resolves.toBeUndefined();
  });
});
