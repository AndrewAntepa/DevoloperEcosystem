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
