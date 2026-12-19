package com.developerecosystem.devpulse.domain.error;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ErrorEventRepository {

    ErrorEvent save(ErrorEvent event);

    List<ErrorEvent> findLatestByServiceId(UUID serviceId, int limit);

    List<ErrorEvent> findLatestByServiceId(UUID serviceId, int page, int size);

    long countByServiceIdIn(Collection<UUID> serviceIds);
}
