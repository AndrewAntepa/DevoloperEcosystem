package com.developerecosystem.appdock.infrastructure.persistence;

import com.developerecosystem.appdock.domain.deployment.Deployment;
import com.developerecosystem.appdock.domain.deployment.DeploymentStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "deployments", schema = "appdock")
public class DeploymentJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "server_id", nullable = false)
    private UUID serverId;

    @Column(name = "project_id")
    private UUID projectId;

    @Column(nullable = false, length = 100)
    private String version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DeploymentStatus status;

    @Column(name = "deployed_at", nullable = false)
    private Instant deployedAt;

    @Column(name = "log_output", columnDefinition = "TEXT")
    private String logOutput;

    @Column(name = "previous_deployment_id")
    private UUID previousDeploymentId;

    protected DeploymentJpaEntity() {
    }

    private DeploymentJpaEntity(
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
        this.id = id;
        this.ownerId = ownerId;
        this.serverId = serverId;
        this.projectId = projectId;
        this.version = version;
        this.status = status;
        this.deployedAt = deployedAt;
        this.logOutput = logOutput;
        this.previousDeploymentId = previousDeploymentId;
    }

    static DeploymentJpaEntity fromDomain(Deployment deployment) {
        return new DeploymentJpaEntity(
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

    Deployment toDomain() {
        return new Deployment(
                id,
                ownerId,
                serverId,
                projectId,
                version,
                status,
                deployedAt,
                logOutput,
                previousDeploymentId
        );
    }
}
