package com.developerecosystem.devvault.api.project;

import com.developerecosystem.devpulse.api.MonitoringSummaryApi.MonitoringSummary;
import com.developerecosystem.devvault.application.project.ProjectOverview;
import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ProjectOverviewResponse(
        ProjectResponse project,
        MonitoringSummaryResponse monitoring
) {

    public static ProjectOverviewResponse from(ProjectOverview overview) {
        MonitoringSummary summary = overview.monitoring();
        MonitoringSummaryResponse monitoring = summary == null
                ? null
                : new MonitoringSummaryResponse(summary.serviceCount(), summary.errorCount());

        return new ProjectOverviewResponse(
                ProjectResponse.from(overview.project()),
                monitoring
        );
    }

    public record MonitoringSummaryResponse(long serviceCount, long errorCount) {
    }
}
