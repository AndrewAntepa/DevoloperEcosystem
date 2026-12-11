package com.developerecosystem.appdock.infrastructure.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.appdock.domain.server.Server;
import com.developerecosystem.appdock.domain.server.ServerRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "ecosystem.modules.appdock", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ServerRepositoryAdapter implements ServerRepository {

    private final ServerJpaRepository serverJpaRepository;

    public ServerRepositoryAdapter(ServerJpaRepository serverJpaRepository) {
        this.serverJpaRepository = serverJpaRepository;
    }

    @Override
    public Server save(Server server) {
        return serverJpaRepository.save(ServerJpaEntity.fromDomain(server)).toDomain();
    }

    @Override
    public Optional<Server> findByIdAndOwnerId(UUID id, UUID ownerId) {
        return serverJpaRepository.findByIdAndOwnerId(id, ownerId)
                .map(ServerJpaEntity::toDomain);
    }

    @Override
    public List<Server> findAllByOwnerId(UUID ownerId) {
        return serverJpaRepository.findAllByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
                .map(ServerJpaEntity::toDomain)
                .toList();
    }
}
