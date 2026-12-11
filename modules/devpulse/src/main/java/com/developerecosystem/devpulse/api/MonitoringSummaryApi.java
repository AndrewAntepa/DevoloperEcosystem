package com.developerecosystem.devpulse.api;

import java.util.UUID;

/**
 * Public contract for other modules that need aggregated monitoring data.
 */
public interface MonitoringSummaryApi {

    MonitoringSummary getSummary(UUID projectId);

    record MonitoringSummary(UUID projectId, long serviceCount, long errorCount) {
    }
}
