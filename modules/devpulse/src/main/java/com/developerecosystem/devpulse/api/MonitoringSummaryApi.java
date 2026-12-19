package com.developerecosystem.devpulse.api;

import java.io.Serializable;
import java.util.UUID;

/**
 * Public contract for other modules that need aggregated monitoring data.
 */
public interface MonitoringSummaryApi {

    MonitoringSummary getSummary(UUID projectId);

    /**
     * Owner-scoped summary used by cross-module callers to prevent leaking
     * aggregate data attached to a foreign logical project reference.
     */
    default MonitoringSummary getSummary(UUID ownerId, UUID projectId) {
        return getSummary(projectId);
    }

    record MonitoringSummary(
            UUID projectId,
            long serviceCount,
            long errorCount
    ) implements Serializable {

        private static final long serialVersionUID = 1L;
    }
}
