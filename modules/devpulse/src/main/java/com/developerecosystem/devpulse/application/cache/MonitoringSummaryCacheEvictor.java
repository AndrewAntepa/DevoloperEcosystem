package com.developerecosystem.devpulse.application.cache;

import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "ecosystem.modules.devpulse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MonitoringSummaryCacheEvictor {

    @CacheEvict(
            cacheNames = "monitoringSummary",
            key = "#ownerId + ':' + #projectId",
            condition = "#projectId != null"
    )
    public void evict(UUID ownerId, UUID projectId) {
        // Cache eviction is handled by the Spring Cache interceptor.
    }
}
