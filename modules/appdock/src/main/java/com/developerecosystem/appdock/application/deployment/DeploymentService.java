package com.developerecosystem.appdock.application.deployment;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.appdock.application.server.ServerNotFoundException;
import com.developerecosystem.appdock.domain.deployment.Deployment;
import com.developerecosystem.appdock.domain.deployment.DeploymentRepository;
import com.developerecosystem.appdock.domain.deployment.DeploymentStatus;
import com.developerecosystem.appdock.domain.server.ServerRepository;
import com.developerecosystem.shared.pagination.PageQuery;
import com.developerecosystem.shared.project.ProjectAccessApi;
import java.util.List;
import java.util.Optional;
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
    private final Optional<ProjectAccessApi> projectAccessApi;

    public DeploymentService(
            DeploymentRepository deploymentRepository,
            ServerRepository serverRepository,
            DeploymentEventPublisher eventPublisher,
            Optional<ProjectAccessApi> projectAccessApi
    ) {
        this.deploymentRepository = deploymentRepository;
        this.serverRepository = serverRepository;
        this.eventPublisher = eventPublisher;
        this.projectAccessApi = projectAccessApi;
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
        validateProjectReference(ownerId, projectId);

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

    @Transactional(readOnly = true)
    public List<Deployment> list(
            UUID ownerId,
            UUID projectId,
            UUID serverId,
            Integer page,
            Integer size
    ) {
        PageQuery pageQuery = PageQuery.of(page, size);
        return deploymentRepository.findAll(
                ownerId,
                projectId,
                serverId,
                pageQuery.page(),
                pageQuery.size()
        );
    }

    private void validateProjectReference(UUID ownerId, UUID projectId) {
        if (projectId == null) {
            return;
        }
        if (projectAccessApi.isEmpty() || !projectAccessApi.get().isOwnedBy(projectId, ownerId)) {
            throw new InvalidProjectReferenceException(projectId);
        }
    }
}
