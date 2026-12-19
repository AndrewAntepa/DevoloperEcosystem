# DevVault Module

## Projects API

Base path: `/api/v1/devvault/projects`

All endpoints require a valid `Authorization: Bearer <jwt>` header. The owner is
always taken from the JWT; `owner_id` is never accepted from the request body.
Access to a project owned by another user returns `404 Not Found`.

| Method | Path | Description |
|---|---|---|
| `POST` | `/` | Creates a project for the current user |
| `GET` | `/` | Lists projects of the current user |
| `GET` | `/{id}` | Returns one project of the current user |
| `GET` | `/{id}/overview` | Returns the project plus optional DevPulse monitoring summary |
| `PATCH` | `/{id}` | Updates supplied fields of a project |
| `DELETE` | `/{id}` | Deletes a project of the current user |

### Create

```json
{
  "name": "Developer Ecosystem",
  "description": "Modular monolith",
  "repoUrl": "https://github.com/example/developer-ecosystem"
}
```

Response: `201 Created`

### Update

Only non-null fields are applied. An empty `description` or `repoUrl` clears the
field. Response: `200 OK` with the updated project.

### Project response

```json
{
  "id": "7f3c6b7e-6b9a-4f7e-9d2a-1a2b3c4d5e6f",
  "ownerId": "11111111-1111-1111-1111-111111111111",
  "name": "Developer Ecosystem",
  "description": "Modular monolith",
  "repoUrl": "https://github.com/example/developer-ecosystem",
  "createdAt": "2026-12-12T00:00:00Z",
  "updatedAt": "2026-12-12T00:00:00Z"
}
```

### Project overview

`GET /api/v1/devvault/projects/{id}/overview` returns the project and, when the
DevPulse module is available, its monitoring summary.

```json
{
  "project": {
    "id": "7f3c6b7e-6b9a-4f7e-9d2a-1a2b3c4d5e6f",
    "ownerId": "11111111-1111-1111-1111-111111111111",
    "name": "Developer Ecosystem",
    "description": "Modular monolith",
    "repoUrl": "https://github.com/example/developer-ecosystem",
    "createdAt": "2026-12-12T00:00:00Z",
    "updatedAt": "2026-12-12T00:00:00Z"
  },
  "monitoring": {
    "serviceCount": 2,
    "errorCount": 5
  }
}
```

DevVault depends only on the public `com.developerecosystem.devpulse.api`
package and injects `Optional<MonitoringSummaryApi>`. Without a DevPulse bean the
`monitoring` field is omitted. DevVault implements
`com.developerecosystem.shared.project.ProjectAccessApi` so other modules can
verify that a logical `projectId` belongs to the current user without accessing
DevVault internals.

## Project notes API

Base path: `/api/v1/devvault/projects/{projectId}/notes`

All endpoints require a Bearer JWT and verify both project ownership and note
ownership. Notes have one of three types: `NOTE`, `DOC`, `ADR`.

| Method | Path | Description |
|---|---|---|
| `POST` | `/` | Creates a note for an owned project |
| `GET` | `/` | Lists notes ordered by `updatedAt` desc; optional `?type=NOTE\|DOC\|ADR` |
| `PUT` | `/{noteId}` | Updates `type`, `title` and `content` of an owned note |
| `DELETE` | `/{noteId}` | Deletes an owned note |

```json
{
  "type": "ADR",
  "title": "Use modular monolith",
  "content": "Decision context and consequences..."
}
```

Foreign projects or notes return `404 Not Found`. Deleting a project cascades to
its notes via the database foreign key.

## Database

- Schema: `devvault`
- Migrations:
  - `V1__create_projects.sql`
  - `V2__add_indexes.sql`
  - `V3__create_project_notes.sql`
- Flyway history: isolated in the `devvault` schema
- Tables: `devvault.projects`, `devvault.project_notes` (FK to projects with
  `ON DELETE CASCADE`, index on `(owner_id, project_id, updated_at)`)

The module stores `owner_id` as a plain UUID. There is intentionally no foreign
key to `core.users`: modules are data-isolated and may only reference each other
through public `api` contracts or domain events.
