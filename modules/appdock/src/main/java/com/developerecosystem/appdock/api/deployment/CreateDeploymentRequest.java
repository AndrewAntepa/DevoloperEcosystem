package com.developerecosystem.appdock.api.deployment;

import com.developerecosystem.appdock.domain.deployment.DeploymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateDeploymentRequest(
        @NotNull(message = "serverId must not be null")
        UUID serverId,

        UUID projectId,

        @NotBlank(message = "version must not be blank")
        @Size(max = 100, message = "version must not exceed 100 characters")
        String version,

        DeploymentStatus status,

        @Size(max = 100000, message = "logOutput must not exceed 100000 characters")
        String logOutput,

        UUID previousDeploymentId
) {
}
