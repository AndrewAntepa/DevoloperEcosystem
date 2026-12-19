# Shared Module

## Integration events

### `DeploymentCompletedEvent`

Published by AppDock after a deployment is registered. It is an immutable Java
record with no Spring or JPA dependencies.

```java
public record DeploymentCompletedEvent(
        UUID deploymentId,
        UUID projectId,
        UUID serverId,
        UUID ownerId,
        String version,
        Instant completedAt
) {
}
```

`projectId` may be `null` because a deployment does not have to reference a
DevVault project. Other modules should consume this event through a shared
application event listener and must not access AppDock internals directly.

SafeBox consumes this event to create release records idempotently by
`deploymentId`.

## Project ownership contract

### `ProjectAccessApi`

```java
public interface ProjectAccessApi {
    boolean isOwnedBy(UUID projectId, UUID ownerId);
}
```

Pure Java interface in `com.developerecosystem.shared.project`, implemented by
DevVault.

## Pagination helper

`com.developerecosystem.shared.pagination.PageQuery` normalizes `page`/`size`
request parameters (default page `0`, size `20`, maximum size `100`). It is a
pure Java record with no framework dependencies and is used by module services
without exposing Spring Data types into domain repositories. DevPulse, AppDock and SafeBox use it (via `Optional`) to reject
references to foreign project ids without creating cross-module internals imports
or dependency cycles.
