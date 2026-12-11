package com.developerecosystem.devvault.api.project;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devvault.application.project.ProjectOverview;
import com.developerecosystem.devvault.application.project.ProjectOverviewService;
import com.developerecosystem.devvault.application.project.ProjectService;
import com.developerecosystem.devvault.domain.project.Project;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/devvault/projects")
@ConditionalOnProperty(prefix = "ecosystem.modules.devvault", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectOverviewService projectOverviewService;

    public ProjectController(
            ProjectService projectService,
            ProjectOverviewService projectOverviewService
    ) {
        this.projectService = projectService;
        this.projectOverviewService = projectOverviewService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse create(
            Authentication authentication,
            @Valid @RequestBody CreateProjectRequest request
    ) {
        Project project = projectService.create(
                currentUserId(authentication),
                request.name(),
                request.description(),
                request.repoUrl()
        );
        return ProjectResponse.from(project);
    }

    @GetMapping
    public List<ProjectResponse> list(Authentication authentication) {
        return projectService.list(currentUserId(authentication)).stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @GetMapping("/{projectId}")
    public ProjectResponse get(Authentication authentication, @PathVariable UUID projectId) {
        return ProjectResponse.from(projectService.get(currentUserId(authentication), projectId));
    }

    @GetMapping("/{projectId}/overview")
    public ProjectOverviewResponse overview(
            Authentication authentication,
            @PathVariable UUID projectId
    ) {
        ProjectOverview overview = projectOverviewService.getOverview(
                currentUserId(authentication),
                projectId
        );
        return ProjectOverviewResponse.from(overview);
    }

    @PatchMapping("/{projectId}")
    public ProjectResponse update(
            Authentication authentication,
            @PathVariable UUID projectId,
            @Valid @RequestBody UpdateProjectRequest request
    ) {
        Project project = projectService.update(
                currentUserId(authentication),
                projectId,
                request.name(),
                request.description(),
                request.repoUrl()
        );
        return ProjectResponse.from(project);
    }

    @DeleteMapping("/{projectId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication authentication, @PathVariable UUID projectId) {
        projectService.delete(currentUserId(authentication), projectId);
    }

    private static UUID currentUserId(Authentication authentication) {
        return UUID.fromString(authentication.getName());
    }
}
