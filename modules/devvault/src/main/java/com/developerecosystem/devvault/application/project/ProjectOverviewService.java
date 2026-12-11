package com.developerecosystem.devvault.application.project;

import com.developerecosystem.devpulse.api.MonitoringSummaryApi;
import com.developerecosystem.devpulse.api.MonitoringSummaryApi.MonitoringSummary;
import com.developerecosystem.devvault.domain.project.Project;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProjectOverviewService {

    private final ProjectService projectService;
    private final Optional<MonitoringSummaryApi> monitoringSummaryApi;

    public ProjectOverviewService(
            ProjectService projectService,
            Optional<MonitoringSummaryApi> monitoringSummaryApi
    ) {
        this.projectService = projectService;
        this.monitoringSummaryApi = monitoringSummaryApi;
    }

    public ProjectOverview getOverview(UUID ownerId, UUID projectId) {
        Project project = projectService.get(ownerId, projectId);
        MonitoringSummary monitoring = monitoringSummaryApi
                .map(api -> api.getSummary(projectId))
                .orElse(null);

        return new ProjectOverview(project, monitoring);
    }
}
