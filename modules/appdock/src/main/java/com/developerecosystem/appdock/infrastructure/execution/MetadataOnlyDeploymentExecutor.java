package com.developerecosystem.appdock.infrastructure.execution;

import com.developerecosystem.appdock.application.deployment.DeploymentExecutor;
import com.developerecosystem.appdock.domain.deployment.Deployment;
import java.util.Objects;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Safe default executor: records deployment metadata without running any
 * shell or SSH commands.
 */
@Component
@ConditionalOnProperty(prefix = "ecosystem.modules.appdock", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MetadataOnlyDeploymentExecutor implements DeploymentExecutor {

    @Override
    public DeploymentExecution execute(Deployment deployment) {
        Objects.requireNonNull(deployment, "deployment must not be null");
        String logOutput = deployment.logOutput();
        if (logOutput == null || logOutput.isBlank()) {
            logOutput = "Metadata-only deployment: serverId=%s version=%s status=%s (no remote execution)"
                    .formatted(
                            deployment.serverId(),
                            deployment.version(),
                            deployment.status()
                    );
        }
        return new DeploymentExecution(deployment.status(), logOutput);
    }
}
