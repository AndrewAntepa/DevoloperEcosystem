package com.developerecosystem.appdock.api.deployment;

import com.developerecosystem.appdock.domain.deployment.Deployment;
import com.developerecosystem.appdock.domain.deployment.DeploymentStatus;
import java.time.Instant;
import java.util.UUID;

public record DeploymentResponse(
        UUID id,
        UUID ownerId,
        UUID serverId,
        UUID projectId,
        String version,
        DeploymentStatus status,
        Instant deployedAt,
        String logOutput,
        UUID previousDeploymentId
) {

    public static DeploymentResponse from(Deployment deployment) {
        return new DeploymentResponse(
                deployment.id(),
                deployment.ownerId(),
                deployment.serverId(),
                deployment.projectId(),
                deployment.version(),
                deployment.status(),
                deployment.deployedAt(),
                deployment.logOutput(),
                deployment.previousDeploymentId()
        );
    }
}
