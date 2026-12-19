package com.developerecosystem.devpulse.domain.error;

import java.util.Map;

public record ErrorStats(
        Map<ErrorLevel, Long> countsByLevel,
        long totalErrors,
        long uniqueGroups
) {
}
