# AppDock Module

## Servers API

Base path: `/api/v1/appdock/servers`

All endpoints require a valid `Authorization: Bearer <jwt>` header and are
scoped to the current user's `owner_id`.

| Method | Path | Description |
|---|---|---|
| `POST` | `/` | Registers a server |
| `GET` | `/` | Lists the current user's servers |

### Create server

```json
{
  "name": "Production API",
  "host": "api.example.com",
  "environment": "PROD"
}
```

`environment` is one of `DEV`, `STAGING`, `PROD`. Response: `201 Created`.

## Deployments API

Base path: `/api/v1/appdock/deployments`

| Method | Path | Description |
|---|---|---|
| `POST` | `/` | Registers a deployment and publishes an event |
| `GET` | `/` | Lists deployments; optional `?projectId=`, `?serverId=`, `?page=` (default 0), `?size=` (default 20, max 100) |

### Create deployment

```json
{
  "serverId": "44444444-4444-4444-4444-444444444444",
  "projectId": "33333333-3333-3333-3333-333333333333",
  "version": "1.4.0",
  "status": "SUCCESS",
  "logOutput": "Build succeeded\\nUploaded artifacts",
  "previousDeploymentId": "55555555-5555-5555-5555-555555555555"
}
```

`projectId` is optional and is a logical reference to DevVault (no database FK);
if supplied, it must belong to the current user or the request returns `404 Not
Found`. The server must also be owned by the current user. `logOutput` and
`previousDeploymentId` are optional; when `previousDeploymentId` is supplied it
must reference a deployment owned by the current user (`404` otherwise).
`status` defaults to `SUCCESS` and accepts `PENDING`, `IN_PROGRESS`, `SUCCESS`,
`FAILED`, `ROLLED_BACK`. All list endpoints are filtered by the JWT owner and
return `logOutput` plus `previousDeploymentId`.

## Deployment execution port

`com.developerecosystem.appdock.application.deployment.DeploymentExecutor` is a
clean application port for a deployment step. The default infrastructure
implementation `MetadataOnlyDeploymentExecutor` never runs shell or SSH commands:
it preserves the requested status and records explicit `logOutput` or a
metadata-only log line. A future SSH/agent executor can replace the bean without
changing `DeploymentService` business logic.

Only a deployment with status `SUCCESS` triggers the infrastructure adapter
`SpringDeploymentEventPublisher`, which publishes `DeploymentCompletedEvent`
through `ApplicationEventPublisher`. Failed, pending and rolled-back deployments
do not produce a release.

## Database

- Schema: `appdock`
- Migrations:
  - `V1__create_appdock_tables.sql`
  - `V2__add_indexes.sql`
  - `V3__add_deployment_logs_and_notes.sql`
- Flyway history: isolated in the `appdock` schema
- Tables:
  - `appdock.servers`
  - `appdock.deployments` with an internal FK to `appdock.servers`,
    `log_output` and `previous_deployment_id`
- `deployments.project_id` is intentionally not linked to `devvault.projects`.
