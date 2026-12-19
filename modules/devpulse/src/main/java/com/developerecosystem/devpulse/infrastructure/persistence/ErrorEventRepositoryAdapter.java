package com.developerecosystem.devpulse.infrastructure.persistence;

import com.developerecosystem.devpulse.domain.error.ErrorEvent;
import com.developerecosystem.devpulse.domain.error.ErrorEventRepository;
import com.developerecosystem.devpulse.domain.error.ErrorGroup;
import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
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

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "occurredAt")
        );
        return errorEventJpaRepository.findAll(serviceSpecification(serviceId, null, null, null), pageable)
                .stream()
                .map(ErrorEventJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<ErrorEvent> searchByServiceId(
            UUID serviceId,
            ErrorLevel level,
            Instant from,
            Instant to,
            int page,
            int size
    ) {
        if (page < 0) {
            throw new IllegalArgumentException("page must not be negative");
        }
        if (size <= 0) {
            throw new IllegalArgumentException("size must be positive");
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "occurredAt")
        );
        return errorEventJpaRepository.findAll(
                        serviceSpecification(serviceId, level, from, to),
                        pageable
                )
                .stream()
                .map(ErrorEventJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<ErrorGroup> findErrorGroups(UUID serviceId, Instant from, Instant to) {
        return errorEventJpaRepository.findErrorGroups(serviceId, from, to).stream()
                .map(group -> new ErrorGroup(
                        group.getFingerprint(),
                        group.getLevel(),
                        group.getSampleMessage(),
                        group.getCount(),
                        group.getFirstSeenAt(),
                        group.getLastSeenAt()
                ))
                .toList();
    }

    @Override
    public Map<ErrorLevel, Long> countByLevel(UUID serviceId, Instant from, Instant to) {
        Map<ErrorLevel, Long> counts = new EnumMap<>(ErrorLevel.class);
        for (ErrorLevel level : ErrorLevel.values()) {
            counts.put(level, 0L);
        }
        for (ErrorLevelCountProjection count : errorEventJpaRepository.countByLevel(
                serviceId,
                from,
                to
        )) {
            counts.put(count.getLevel(), count.getCount());
        }
        return counts;
    }

    @Override
    public long countDistinctFingerprints(UUID serviceId, Instant from, Instant to) {
        return errorEventJpaRepository.countDistinctFingerprints(serviceId, from, to);
    }

    @Override
    public long countByServiceIdIn(Collection<UUID> serviceIds) {
        if (serviceIds.isEmpty()) {
            return 0;
        }
        return errorEventJpaRepository.countByServiceIdIn(serviceIds);
    }

    private static Specification<ErrorEventJpaEntity> serviceSpecification(
            UUID serviceId,
            ErrorLevel level,
            Instant from,
            Instant to
    ) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.equal(root.get("serviceId"), serviceId));
            if (level != null) {
                predicates.add(criteriaBuilder.equal(root.get("level"), level));
            }
            if (from != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                        root.get("occurredAt"),
                        from
                ));
            }
            if (to != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(
                        root.get("occurredAt"),
                        to
                ));
            }
            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
