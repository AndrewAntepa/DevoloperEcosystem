package com.developerecosystem.devpulse.infrastructure.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devpulse.domain.error.ErrorEvent;
import com.developerecosystem.devpulse.domain.error.ErrorEventRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "ecosystem.modules.devpulse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ErrorEventRepositoryAdapter implements ErrorEventRepository {

    private final ErrorEventJpaRepository errorEventJpaRepository;

    public ErrorEventRepositoryAdapter(ErrorEventJpaRepository errorEventJpaRepository) {
        this.errorEventJpaRepository = errorEventJpaRepository;
    }

    @Override
    public ErrorEvent save(ErrorEvent event) {
        return errorEventJpaRepository.save(ErrorEventJpaEntity.fromDomain(event)).toDomain();
    }

    @Override
    public List<ErrorEvent> findLatestByServiceId(UUID serviceId, int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        return findLatestByServiceId(serviceId, 0, limit);
    }

    @Override
    public List<ErrorEvent> findLatestByServiceId(UUID serviceId, int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("page must not be negative");
        }
        if (size <= 0) {
            throw new IllegalArgumentException("size must be positive");
        }

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "occurredAt")
        );
        return errorEventJpaRepository.findAllByServiceId(serviceId, pageRequest).stream()
                .map(ErrorEventJpaEntity::toDomain)
                .toList();
    }

    @Override
    public long countByServiceIdIn(Collection<UUID> serviceIds) {
        if (serviceIds.isEmpty()) {
            return 0;
        }
        return errorEventJpaRepository.countByServiceIdIn(serviceIds);
    }
}
