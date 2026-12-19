package com.developerecosystem.devvault.application.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.developerecosystem.devpulse.api.MonitoringSummaryApi;
import com.developerecosystem.devpulse.api.MonitoringSummaryApi.MonitoringSummary;
import com.developerecosystem.devvault.domain.project.Project;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProjectOverviewServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");

    @Mock
    private ProjectService projectService;

    @Mock
    private MonitoringSummaryApi monitoringSummaryApi;

    @Test
    void returnsProjectWithMonitoringSummaryWhenDevPulseIsAvailable() {
        ProjectOverviewService service = new ProjectOverviewService(
                projectService,
                Optional.of(monitoringSummaryApi)
        );
        Project project = project();
        MonitoringSummary summary = new MonitoringSummary(PROJECT_ID, 2, 5);
        given(projectService.get(OWNER_ID, PROJECT_ID)).willReturn(project);
        given(monitoringSummaryApi.getSummary(OWNER_ID, PROJECT_ID)).willReturn(summary);

        ProjectOverview overview = service.getOverview(OWNER_ID, PROJECT_ID);

        assertThat(overview.project()).isEqualTo(project);
        assertThat(overview.monitoring()).isEqualTo(summary);
    }

    @Test
    void returnsProjectWithoutMonitoringWhenDevPulseIsUnavailable() {
        ProjectOverviewService service = new ProjectOverviewService(
                projectService,
                Optional.empty()
        );
        Project project = project();
        given(projectService.get(OWNER_ID, PROJECT_ID)).willReturn(project);

        ProjectOverview overview = service.getOverview(OWNER_ID, PROJECT_ID);

        assertThat(overview.project()).isEqualTo(project);
        assertThat(overview.monitoring()).isNull();
    }

    @Test
    void rejectsOverviewForProjectOwnedByAnotherUser() {
        ProjectOverviewService service = new ProjectOverviewService(
                projectService,
                Optional.of(monitoringSummaryApi)
        );
        given(projectService.get(OWNER_ID, PROJECT_ID))
                .willThrow(new ProjectNotFoundException(PROJECT_ID));

        assertThatThrownBy(() -> service.getOverview(OWNER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        then(monitoringSummaryApi).shouldHaveNoInteractions();
    }

    private static Project project() {
        Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
        return new Project(
                PROJECT_ID,
                OWNER_ID,
                "Developer Ecosystem",
                "Modular monolith",
                "https://github.com/example/developer-ecosystem",
                createdAt,
                createdAt
        );
    }
}
