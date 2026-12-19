package com.developerecosystem.appdock.application.deployment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.appdock.application.server.ServerNotFoundException;
import com.developerecosystem.appdock.domain.deployment.Deployment;
import com.developerecosystem.appdock.domain.deployment.DeploymentRepository;
import com.developerecosystem.appdock.domain.deployment.DeploymentStatus;
import com.developerecosystem.appdock.domain.server.ServerRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@ConditionalOnProperty(prefix = "ecosystem.modules.appdock", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DeploymentService {

    private static final DeploymentStatus DEFAULT_STATUS = DeploymentStatus.SUCCESS;

    private final DeploymentRepository deploymentRepository;
    private final ServerRepository serverRepository;
    private final DeploymentEventPublisher eventPublisher;

    public DeploymentService(
            DeploymentRepository deploymentRepository,
            ServerRepository serverRepository,
            DeploymentEventPublisher eventPublisher
    ) {
        this.deploymentRepository = deploymentRepository;
        this.serverRepository = serverRepository;
        this.eventPublisher = eventPublisher;
    }

    public Deployment create(
            UUID ownerId,
            UUID serverId,
            UUID projectId,
            String version,
            DeploymentStatus status
    ) {
        serverRepository.findByIdAndOwnerId(serverId, ownerId)
                .orElseThrow(() -> new ServerNotFoundException(serverId));

        Deployment deployment = Deployment.create(
                ownerId,
                serverId,
                projectId,
                version,
                status != null ? status : DEFAULT_STATUS
        );
        Deployment saved = deploymentRepository.save(deployment);
        if (saved.status() == DeploymentStatus.SUCCESS) {
            eventPublisher.publish(saved);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Deployment> list(UUID ownerId, UUID projectId, UUID serverId) {
        return deploymentRepository.findAll(ownerId, projectId, serverId);
    }
}
