package com.developerecosystem.devpulse.infrastructure.ratelimit;

import com.developerecosystem.devpulse.application.service.IngestRateLimitExceededException;
import com.developerecosystem.devpulse.application.service.IngestRateLimiter;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "ecosystem.redis",
        name = "enabled",
        havingValue = "false",
        matchIfMissing = true
)
@ConditionalOnExpression("${ecosystem.modules.devpulse.enabled:true}")
public class InMemoryIngestRateLimiter implements IngestRateLimiter {

    private static final long WINDOW_MILLIS = 60_000L;

    private final Map<UUID, Window> windows = new ConcurrentHashMap<>();
    private final int limit;

    public InMemoryIngestRateLimiter(
            @Value("${ecosystem.devpulse.ingest-rate-limit-per-minute:60}") int limit
    ) {
        if (limit <= 0) {
            throw new IllegalArgumentException("ingest rate limit must be positive");
        }
        this.limit = limit;
    }

    @Override
    public void checkAllowed(UUID serviceId) {
        long now = System.currentTimeMillis();
        Window window = windows.compute(serviceId, (id, current) -> {
            if (current == null || current.expiresAtMillis() <= now) {
                return new Window(1, now + WINDOW_MILLIS);
            }
            return new Window(current.count() + 1, current.expiresAtMillis());
        });

        if (window.count() > limit) {
            throw new IngestRateLimitExceededException(limit);
        }
    }

    private record Window(long count, long expiresAtMillis) {
    }
}
