package com.developerecosystem.devpulse.infrastructure.ratelimit;

import com.developerecosystem.devpulse.application.service.IngestRateLimitExceededException;
import com.developerecosystem.devpulse.application.service.IngestRateLimiter;
import java.time.Duration;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "ecosystem.redis", name = "enabled", havingValue = "true")
@ConditionalOnExpression("${ecosystem.modules.devpulse.enabled:true}")
public class RedisIngestRateLimiter implements IngestRateLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(1);
    private static final String KEY_PREFIX = "devpulse:ingest-rate:";

    private final StringRedisTemplate redisTemplate;
    private final int limit;

    public RedisIngestRateLimiter(
            StringRedisTemplate redisTemplate,
            @Value("${ecosystem.devpulse.ingest-rate-limit-per-minute:60}") int limit
    ) {
        if (limit <= 0) {
            throw new IllegalArgumentException("ingest rate limit must be positive");
        }
        this.redisTemplate = redisTemplate;
        this.limit = limit;
    }

    @Override
    public void checkAllowed(UUID serviceId) {
        String key = KEY_PREFIX + serviceId;
        Long count = redisTemplate.opsForValue().increment(key);

        if (count != null && count == 1L) {
            redisTemplate.expire(key, WINDOW);
        }
        if (count != null && count > limit) {
            throw new IngestRateLimitExceededException(limit);
        }
    }
}
