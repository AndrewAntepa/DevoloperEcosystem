# DevPulse Module

## Monitored services API

Base path: `/api/v1/devpulse/services`

All endpoints require a valid `Authorization: Bearer <jwt>` header. Services are
always scoped to the current user's `owner_id`.

| Method | Path | Description |
|---|---|---|
| `POST` | `/` | Creates a service and returns its API key once |
| `GET` | `/` | Lists the current user's services; optional `?projectId=` filter |
| `POST` | `/{id}/rotate-key` | Replaces the service API key and returns the new key once |
| `POST` | `/{id}/revoke-key` | Revokes the service API key immediately (`204 No Content`) |
| `GET` | `/{id}/errors` | Returns errors of an owned service; filters `?level=`, `?from=`, `?to=` (ISO-8601) and pagination `?page=0&size=20` (max 100) |
| `GET` | `/{id}/error-groups` | Groups errors by fingerprint (optional `?from=` / `?to=` window) |
| `GET` | `/{id}/stats` | Returns `countsByLevel`, `totalErrors`, `uniqueGroups` (optional `?from=` / `?to=`) |

### Create service

```json
{
  "name": "Production API",
  "projectId": "33333333-3333-3333-3333-333333333333"
}
```

`projectId` is optional and is a logical reference to a DevVault project; there
is no database foreign key between modules. If supplied, ownership is checked via
`com.developerecosystem.shared.project.ProjectAccessApi`; a missing or foreign
project returns `404 Not Found`.

Response: `201 Created`

```json
{
  "id": "44444444-4444-4444-4444-444444444444",
  "ownerId": "11111111-1111-1111-1111-111111111111",
  "projectId": "33333333-3333-3333-3333-333333333333",
  "name": "Production API",
  "apiKey": "<plain API key, returned only once>",
  "createdAt": "2026-12-12T00:00:00Z"
}
```

Only the SHA-256 hash of the API key is persisted. Keys are generated with
`SecureRandom`, and hash comparison uses `MessageDigest.isEqual` (constant-time).
`rotate-key` invalidates the previous key and returns the new plain key once;
`revoke-key` replaces the stored hash with an unissued random key so the old key
is rejected immediately. Both endpoints verify service ownership and return `404`
for a foreign service.

## Error ingestion API

`POST /api/v1/devpulse/ingest/errors`

This endpoint does not use JWT. External applications authenticate with the
plain API key in the `X-API-Key` header.

```json
{
  "level": "ERROR",
  "message": "Database unavailable",
  "stackTrace": "java.sql.SQLException: ...",
  "occurredAt": "2026-12-12T00:00:00Z"
}
```

`level` is one of `DEBUG`, `INFO`, `WARN`, `ERROR`, `CRITICAL`, `FATAL`.
Each error event stores a deterministic `fingerprint`: SHA-256 over `level`, the
normalized `message` and the first significant `stackTrace` line (when present).
The error event response includes `fingerprint`.

The errors list supports `level` (`DEBUG|INFO|WARN|ERROR|CRITICAL|FATAL`),
`from`/`to` (ISO-8601 `Instant` bounds on `occurredAt`), `page` (zero-based,
default `0`) and `size` (default `20`, clamped to at most `100`) while keeping
the JSON array response shape.

`GET /api/v1/devpulse/services/{id}/error-groups` returns grouped errors:

```json
[
  {
    "fingerprint": "64-char-sha256",
    "level": "ERROR",
    "sampleMessage": "Database unavailable",
    "count": 2,
    "firstSeenAt": "2026-02-01T10:00:00Z",
    "lastSeenAt": "2026-02-01T11:00:00Z"
  }
]
```

`GET /api/v1/devpulse/services/{id}/stats` returns totals for the optional
`from`/`to` window:

```json
{
  "countsByLevel": {"DEBUG": 0, "INFO": 0, "WARN": 1, "ERROR": 2, "CRITICAL": 0, "FATAL": 0},
  "totalErrors": 3,
  "uniqueGroups": 2
}
```

All analytics endpoints verify `ownerId`; a foreign service returns `404 Not Found`.

`occurredAt` is optional and defaults to the current time. `message` is limited
to 1000 characters and `stackTrace` to 10000 characters (`400 Bad Request` when
exceeded). Response: `201 Created` with the stored error event. Invalid, revoked
or missing API keys return `401 Unauthorized`.

## Public module contract

`com.developerecosystem.devpulse.api.MonitoringSummaryApi` exposes project
monitoring totals for future DevVault integration:

```java
MonitoringSummary getSummary(UUID projectId);
MonitoringSummary getSummary(UUID ownerId, UUID projectId);

record MonitoringSummary(UUID projectId, long serviceCount, long errorCount) {
}
```

DevVault calls the owner-scoped overload; legacy one-argument calls remain for
compatibility. This prevents services referencing a foreign logical `projectId`
from leaking into another user's overview aggregates.

## Caching

`MonitoringSummaryService.getSummary(ownerId, projectId)` is cached under
`monitoringSummary` with `ownerId:projectId` as the key. The Redis cache TTL is 60 seconds. The cache is evicted
when a service is created and when a new error is ingested, if the service has a
`projectId`.

Tests use `spring.cache.type=simple`, so no Redis is required.

## Rate limiting

`POST /api/v1/devpulse/ingest/errors` is limited per service:

```yaml
ecosystem:
  devpulse:
    ingest-rate-limit-per-minute: 60
```

The `IngestRateLimiter` port has two implementations:

- `RedisIngestRateLimiter` — counter in Redis, active when
  `ecosystem.redis.enabled=true`;
- `InMemoryIngestRateLimiter` — `ConcurrentHashMap` with one-minute windows,
  active when `ecosystem.redis.enabled=false`.

Requests above the limit return `429 Too Many Requests` as `ProblemDetail`.

## Database

- Schema: `devpulse`
- Migrations:
  - `V1__create_monitoring_tables.sql`
  - `V2__add_indexes.sql`
  - `V3__add_error_fingerprint.sql`
- Flyway history: isolated in the `devpulse` schema
- Tables:
  - `devpulse.monitored_services` — owner-scoped services with unique API key hash
  - `devpulse.error_events` — errors with an internal FK to `monitored_services`
    and `fingerprint` indexed by `(service_id, fingerprint, occurred_at)`
- There is no FK from `project_id` to `devvault.projects`: modules are data-isolated.
