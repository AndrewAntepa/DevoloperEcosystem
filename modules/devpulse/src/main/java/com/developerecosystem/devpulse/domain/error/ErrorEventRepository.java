package com.developerecosystem.devpulse.domain.error;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface ErrorEventRepository {

    ErrorEvent save(ErrorEvent event);

    List<ErrorEvent> findLatestByServiceId(UUID serviceId, int limit);

    List<ErrorEvent> findLatestByServiceId(UUID serviceId, int page, int size);

    List<ErrorEvent> searchByServiceId(
            UUID serviceId,
            ErrorLevel level,
            Instant from,
            Instant to,
            int page,
            int size
    );

    List<ErrorGroup> findErrorGroups(UUID serviceId, Instant from, Instant to);

    Map<ErrorLevel, Long> countByLevel(UUID serviceId, Instant from, Instant to);

    long countDistinctFingerprints(UUID serviceId, Instant from, Instant to);

    long countByServiceIdIn(Collection<UUID> serviceIds);
}
