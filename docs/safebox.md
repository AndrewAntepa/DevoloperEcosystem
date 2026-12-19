# SafeBox Module

## Backups API

Base path: `/api/v1/safebox/backups`

All endpoints require a valid `Authorization: Bearer <jwt>` header. Resources are
scoped to the current user's `owner_id`.

| Method | Path | Description |
|---|---|---|
| `POST` | `/` | Registers a backup |
| `GET` | `/` | Lists backups; optional `?projectId=` filter |

### Create backup

```json
{
  "projectId": "33333333-3333-3333-3333-333333333333",
  "label": "Nightly backup",
  "storagePath": "/backups/nightly.tar.gz",
  "checksumSha256": "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b2b0b822cd15d6c15b0f00a08"
}
```

`projectId` is optional and is a logical reference to DevVault (no database FK);
if supplied, it must belong to the current user or the request returns `404 Not
Found`. Backups and releases lists are always filtered by the JWT owner, keep the JSON
array response shape, and support `?page=` (zero-based, default 0) and
`?size=` (default 20, clamped to max 100).
Response: `201 Created`.

## Releases API

Base path: `/api/v1/safebox/releases`

All endpoints require a Bearer JWT and are scoped to the current user's
`ownerId`.

| Method | Path | Description |
|---|---|---|
| `POST` | `/` | Creates a release manually with optional `projectId`, `backupId` and PatchNote fields |
| `PUT` | `/{releaseId}/patch-note` | Fills or updates PatchNote for any owned release |
| `GET` | `/` | Lists releases with PatchNote; optional `?projectId=`, `?page=` (default 0), `?size=` (default 20, max 100) |

Releases are also created automatically from `DeploymentCompletedEvent`; the
listener is idempotent by `deploymentId`, so a repeated event does not create a
duplicate release. Automatic releases can be edited with the same
`PUT /{releaseId}/patch-note` endpoint.

### Create release

```json
{
  "version": "2.0.0",
  "projectId": "33333333-3333-3333-3333-333333333333",
  "backupId": "66666666-6666-6666-6666-666666666666",
  "summary": "Release summary",
  "newFeatures": "What is new",
  "bugFixes": "Fixed issues",
  "knownIssues": "Known limitations"
}
```

### PatchNote

`PUT /api/v1/safebox/releases/{releaseId}/patch-note`

```json
{
  "summary": "Release summary",
  "newFeatures": "What is new",
  "bugFixes": "Fixed issues",
  "knownIssues": "Known limitations"
}
```

`projectId` and `backupId` must belong to the current user, otherwise `404` is
returned. A foreign release returns `404`. `GET /api/v1/safebox/releases`
includes `summary`, `newFeatures`, `bugFixes`, `knownIssues` and `updatedAt`
in every release object.

## AppDock integration

`DeploymentCompletedEventListener` in the infrastructure layer consumes
`com.developerecosystem.shared.event.DeploymentCompletedEvent` via
`@TransactionalEventListener(phase = AFTER_COMMIT)`. Release registration runs
in `REQUIRES_NEW`, so a rolled-back deployment transaction cannot create a
release, and listener failures are logged without failing the deployment. The
release stores the event owner, project, deployment id, version and completion
time.

## Database

- Schema: `safebox`
- Migrations:
  - `V1__create_safebox_tables.sql`
  - `V2__add_indexes.sql`
  - `V3__add_release_patch_notes.sql`
- Flyway history: isolated in the `safebox` schema
- Tables:
  - `safebox.backups`
  - `safebox.releases` with a nullable FK to `safebox.backups` and PatchNote
    columns (`summary`, `new_features`, `bug_fixes`, `known_issues`, `updated_at`)
- `deployment_id` is unique, and `project_id` has no cross-module FK.
