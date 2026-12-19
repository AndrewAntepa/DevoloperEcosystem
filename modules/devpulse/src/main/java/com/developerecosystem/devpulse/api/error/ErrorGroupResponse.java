package com.developerecosystem.devpulse.api.error;

import com.developerecosystem.devpulse.domain.error.ErrorGroup;
import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import java.time.Instant;

public record ErrorGroupResponse(
        String fingerprint,
        ErrorLevel level,
        String sampleMessage,
        long count,
        Instant firstSeenAt,
        Instant lastSeenAt
) {

    public static ErrorGroupResponse from(ErrorGroup group) {
        return new ErrorGroupResponse(
                group.fingerprint(),
                group.level(),
                group.sampleMessage(),
                group.count(),
                group.firstSeenAt(),
                group.lastSeenAt()
        );
    }
}
