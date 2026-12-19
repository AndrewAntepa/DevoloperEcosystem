# Core Module

## Authentication API

Base path: `/api/v1/auth`

| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/register` | public | Registers a user and returns the created profile |
| `POST` | `/login` | public | Verifies credentials and returns a JWT |
| `GET` | `/me` | Bearer JWT | Returns the current user |

### Register

```json
{
  "email": "user@example.com",
  "password": "password123"
}
```

Response: `201 Created`

```json
{
  "id": "7f3c6b7e-6b9a-4f7e-9d2a-1a2b3c4d5e6f",
  "email": "user@example.com",
  "role": "USER",
  "createdAt": "2026-12-12T00:00:00Z"
}
```

### Login

Request body is the same as for registration. Response: `200 OK`

```json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600
}
```

### Current user

```http
GET /api/v1/auth/me
Authorization: Bearer <jwt>
```

Response: `200 OK` with the same profile shape as registration.

### Roles and authorization

Registration always creates a `USER`. All business endpoints are owner-scoped and
require a valid Bearer JWT; foreign resources return `404 Not Found` rather than
leaking their existence. There are no `ADMIN`-only endpoints yet; the read-only
module registry is intentionally available to any authenticated user (including
`USER`) so the UI can render enabled modules. Future administrative endpoints must
declare `@PreAuthorize("hasRole('ADMIN')")`; method security is enabled.

### JWT and production secrets

Tokens are signed and verified with `HS256` only. Signature, expiration, issuer
time and required claims are validated; expired, forged or malformed tokens are
rejected with `401`. `core.jwt.secret` must be at least 32 bytes. When the `prod`
profile is active, startup fails with a clear error if the secret is blank, too
short, contains `change-me` or equals the development default; production must
set `JWT_SECRET` to a unique secret.

### PostgreSQL, migrations and connection pool

Each module owns its Flyway history in its schema (`core`, `devvault`,
`devpulse`, `appdock`, `safebox`). Existing migrations are never edited;
index additions are delivered as per-module `V2__add_indexes.sql` migrations.
HikariCP defaults are explicit in `application.yml`: `maximum-pool-size=10`,
`minimum-idle=2`, `connection-timeout=30s`, `idle-timeout=10m`,
`max-lifetime=30m` (overridable via `DB_POOL_MAX_SIZE`/`DB_POOL_MIN_IDLE`).

### Errors and HTTP limits

All errors use RFC 7807 `ProblemDetail` without stack traces, SQL or internal
class names. Unhandled failures return a generic `500` body and are logged only
server-side. Request limits are configured in `application.yml`: 16 KB max header
size, 1 MB Tomcat form post size, 2 MB swallow size and 10 MB multipart limits.

## Module registry

`GET /api/v1/core/modules` requires a JWT and returns the enabled state of the
business modules:

```json
[
  {"name": "devvault", "enabled": true},
  {"name": "devpulse", "enabled": true},
  {"name": "appdock", "enabled": true},
  {"name": "safebox", "enabled": true}
]
```

The values come from `ecosystem.modules.<name>.enabled` in `application.yml`
(or environment variables such as `ECOSYSTEM_MODULES_DEVPULSE_ENABLED=false`).

## Database

- Schema: `core`
- Migration: `core/src/main/resources/db/migration/core/V1__create_users.sql`
- Table: `core.users` (`id UUID`, `email` unique, `password_hash`, `role`, `created_at`)

## Configuration

| Property | Environment variable | Default |
|---|---|---|
| `spring.datasource.url` | `DB_URL` | `jdbc:postgresql://localhost:5432/developer_ecosystem` |
| `spring.datasource.username` | `DB_USERNAME` | `devecosystem` |
| `spring.datasource.password` | `DB_PASSWORD` | `devecosystem` |
| `core.jwt.secret` | `JWT_SECRET` | development-only placeholder |
| `core.jwt.expiration` | `JWT_EXPIRATION` | `1h` |

The `test` profile uses in-memory H2 in PostgreSQL compatibility mode, so `mvn test` does not require Docker.

`docker-compose.yml` binds PostgreSQL and Redis ports to `127.0.0.1` by default.
For production, override `POSTGRES_PASSWORD`, `JWT_SECRET` and any port mappings
in a separate compose override, and run with `SPRING_PROFILES_ACTIVE=prod`.

## Actuator and graceful shutdown

The application enables Spring Boot Actuator with only `health` and `info`
exposed. Health probes (`/actuator/health/liveness`, `/actuator/health/readiness`)
are enabled and `/actuator/health/**` is public. `/actuator/info` and other
Actuator endpoints require `ROLE_ADMIN`. Graceful shutdown is enabled with a 30s
shutdown phase timeout.

Production profile (`application-prod.yml`) requires environment variables
`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `REDIS_PORT`, `JWT_SECRET`
and `CORS_ALLOWED_ORIGINS`, disables Swagger UI/OpenAPI by default
(`SWAGGER_ENABLED=false`) and uses structured ECS console logging.

Production deployment uses `docker-compose.prod.yml` with `deploy/Caddyfile`
(HTTPS/TLS reverse proxy), `.env.example` as the environment template, no
published PostgreSQL/Redis ports and the `prod` compose profile for application
services (`docker compose -f docker-compose.prod.yml --profile prod up -d`).
Release images are published to `ghcr.io` by the `release-docker.yml` workflow on
`v*` tags or manual dispatch.
