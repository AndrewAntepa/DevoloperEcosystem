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
