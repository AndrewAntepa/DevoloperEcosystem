package com.developerecosystem.devpulse.api.error;

import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import com.developerecosystem.devpulse.domain.error.ErrorStats;
import java.util.Map;

public record ErrorStatsResponse(
        Map<ErrorLevel, Long> countsByLevel,
        long totalErrors,
        long uniqueGroups
) {

    public static ErrorStatsResponse from(ErrorStats stats) {
        return new ErrorStatsResponse(
                stats.countsByLevel(),
                stats.totalErrors(),
                stats.uniqueGroups()
        );
    }
}
