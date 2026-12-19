package com.developerecosystem.devpulse.infrastructure.persistence;

import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import java.time.Instant;

public interface ErrorGroupProjection {

    String getFingerprint();

    ErrorLevel getLevel();

    String getSampleMessage();

    long getCount();

    Instant getFirstSeenAt();

    Instant getLastSeenAt();
}
