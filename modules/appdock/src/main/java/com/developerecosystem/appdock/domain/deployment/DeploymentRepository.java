package com.developerecosystem.appdock.domain.deployment;

import java.util.List;
import java.util.UUID;

public interface DeploymentRepository {

    Deployment save(Deployment deployment);

    List<Deployment> findAll(UUID ownerId, UUID projectId, UUID serverId);

    List<Deployment> findAll(UUID ownerId, UUID projectId, UUID serverId, int page, int size);
}
