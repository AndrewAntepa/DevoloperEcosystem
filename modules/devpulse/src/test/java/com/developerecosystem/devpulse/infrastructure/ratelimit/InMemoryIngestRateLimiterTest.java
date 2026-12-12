package com.developerecosystem.devpulse.infrastructure.ratelimit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.developerecosystem.devpulse.application.service.IngestRateLimitExceededException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InMemoryIngestRateLimiterTest {

    private static final UUID SERVICE_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID OTHER_SERVICE_ID = UUID.fromString("55555555-5555-5555-5555-555555555555");

    @Test
    void allowsRequestsUpToLimitAndRejectsTheNextOne() {
        InMemoryIngestRateLimiter limiter = new InMemoryIngestRateLimiter(2);

        limiter.checkAllowed(SERVICE_ID);
        limiter.checkAllowed(SERVICE_ID);

        assertThatThrownBy(() -> limiter.checkAllowed(SERVICE_ID))
                .isInstanceOf(IngestRateLimitExceededException.class);
    }

    @Test
    void tracksCountersIndependentlyPerService() {
        InMemoryIngestRateLimiter limiter = new InMemoryIngestRateLimiter(1);

        limiter.checkAllowed(SERVICE_ID);
        limiter.checkAllowed(OTHER_SERVICE_ID);

        assertThatThrownBy(() -> limiter.checkAllowed(SERVICE_ID))
                .isInstanceOf(IngestRateLimitExceededException.class);
    }
}
