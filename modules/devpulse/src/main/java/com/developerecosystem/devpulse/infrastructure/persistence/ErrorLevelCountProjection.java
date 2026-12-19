package com.developerecosystem.devpulse.infrastructure.persistence;

import com.developerecosystem.devpulse.domain.error.ErrorLevel;

public interface ErrorLevelCountProjection {

    ErrorLevel getLevel();

    long getCount();
}
