package com.developerecosystem.devvault.application.project;

import com.developerecosystem.devpulse.api.MonitoringSummaryApi.MonitoringSummary;
import com.developerecosystem.devvault.domain.project.Project;

public record ProjectOverview(Project project, MonitoringSummary monitoring) {
}
