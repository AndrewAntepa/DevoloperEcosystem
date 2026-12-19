package com.developerecosystem.devpulse.infrastructure.persistence;

import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ErrorEventJpaRepository
        extends JpaRepository<ErrorEventJpaEntity, UUID>,
        JpaSpecificationExecutor<ErrorEventJpaEntity> {

    List<ErrorEventJpaEntity> findAllByServiceId(UUID serviceId, Pageable pageable);

    long countByServiceIdIn(Collection<UUID> serviceIds);

    @Query("""
            SELECT e.fingerprint AS fingerprint,
                   e.level AS level,
                   MIN(e.message) AS sampleMessage,
                   COUNT(e) AS count,
                   MIN(e.occurredAt) AS firstSeenAt,
                   MAX(e.occurredAt) AS lastSeenAt
            FROM ErrorEventJpaEntity e
            WHERE e.serviceId = :serviceId
              AND (:fromTime IS NULL OR e.occurredAt >= :fromTime)
              AND (:toTime IS NULL OR e.occurredAt <= :toTime)
            GROUP BY e.fingerprint, e.level
            ORDER BY COUNT(e) DESC, MAX(e.occurredAt) DESC
            """)
    List<ErrorGroupProjection> findErrorGroups(
            @Param("serviceId") UUID serviceId,
            @Param("fromTime") Instant from,
            @Param("toTime") Instant to
    );

    @Query("""
            SELECT e.level AS level, COUNT(e) AS count
            FROM ErrorEventJpaEntity e
            WHERE e.serviceId = :serviceId
              AND (:fromTime IS NULL OR e.occurredAt >= :fromTime)
              AND (:toTime IS NULL OR e.occurredAt <= :toTime)
            GROUP BY e.level
            """)
    List<ErrorLevelCountProjection> countByLevel(
            @Param("serviceId") UUID serviceId,
            @Param("fromTime") Instant from,
            @Param("toTime") Instant to
    );

    @Query("""
            SELECT COUNT(DISTINCT e.fingerprint)
            FROM ErrorEventJpaEntity e
            WHERE e.serviceId = :serviceId
              AND (:fromTime IS NULL OR e.occurredAt >= :fromTime)
              AND (:toTime IS NULL OR e.occurredAt <= :toTime)
            """)
    long countDistinctFingerprints(
            @Param("serviceId") UUID serviceId,
            @Param("fromTime") Instant from,
            @Param("toTime") Instant to
    );
}
