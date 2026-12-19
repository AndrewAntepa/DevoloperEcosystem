package com.developerecosystem.appdock.infrastructure.execution;

import static org.assertj.core.api.Assertions.assertThat;

import com.developerecosystem.appdock.application.deployment.DeploymentExecutor.DeploymentExecution;
import com.developerecosystem.appdock.domain.deployment.Deployment;
import com.developerecosystem.appdock.domain.deployment.DeploymentStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MetadataOnlyDeploymentExecutorTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID SERVER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final Instant DEPLOYED_AT = Instant.parse("2026-01-01T00:00:00Z");

    private final MetadataOnlyDeploymentExecutor executor = new MetadataOnlyDeploymentExecutor();

    @Test
    void returnsMetadataOnlyLogAndPreservesStatus() {
        Deployment deployment = deployment(DeploymentStatus.SUCCESS, null);

        DeploymentExecution execution = executor.execute(deployment);

        assertThat(execution.status()).isEqualTo(DeploymentStatus.SUCCESS);
        assertThat(execution.logOutput())
                .contains("Metadata-only deployment")
                .contains(SERVER_ID.toString())
                .contains("1.0.0")
                .doesNotContain("ssh ");
    }

    @Test
    void preservesExplicitLogOutputAndFailedStatus() {
        Deployment deployment = deployment(DeploymentStatus.FAILED, "custom deployment log");

        DeploymentExecution execution = executor.execute(deployment);

        assertThat(execution.status()).isEqualTo(DeploymentStatus.FAILED);
        assertThat(execution.logOutput()).isEqualTo("custom deployment log");
    }

    private static Deployment deployment(DeploymentStatus status, String logOutput) {
        return new Deployment(
                UUID.randomUUID(),
                OWNER_ID,
                SERVER_ID,
                PROJECT_ID,
                "1.0.0",
                status,
                DEPLOYED_AT,
                logOutput,
                null
        );
    }
}
