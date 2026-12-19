package com.developerecosystem.devpulse.domain.error;

import java.time.Instant;

public record ErrorGroup(
        String fingerprint,
        ErrorLevel level,
        String sampleMessage,
        long count,
        Instant firstSeenAt,
        Instant lastSeenAt
) {
}
