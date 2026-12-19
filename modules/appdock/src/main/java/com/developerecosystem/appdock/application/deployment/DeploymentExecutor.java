package com.developerecosystem.appdock.application.deployment;

import com.developerecosystem.appdock.domain.deployment.Deployment;
import com.developerecosystem.appdock.domain.deployment.DeploymentStatus;
import java.util.Objects;

/**
 * Port for executing a deployment step. Implementations may later perform
 * real remote execution (SSH/agent); the default implementation is metadata-only.
 */
public interface DeploymentExecutor {

    DeploymentExecution execute(Deployment deployment);

    record DeploymentExecution(DeploymentStatus status, String logOutput) {

        public DeploymentExecution {
            Objects.requireNonNull(status, "status must not be null");
        }
    }
}
