package com.developerecosystem.devvault.application.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.developerecosystem.devvault.domain.project.Project;
import com.developerecosystem.devvault.domain.project.ProjectRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID OTHER_OWNER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID PROJECT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T00:00:00Z");

    @Mock
    private ProjectRepository projectRepository;

    @InjectMocks
    private ProjectService projectService;

    @Test
    void createAssignsOwnerAndNormalizesFields() {
        given(projectRepository.save(any(Project.class))).willAnswer(invocation -> invocation.getArgument(0));

        Project project = projectService.create(
                OWNER_ID,
                "  My project  ",
                "  Description  ",
                "  https://github.com/example/project  "
        );

        assertThat(project.id()).isNotNull();
        assertThat(project.ownerId()).isEqualTo(OWNER_ID);
        assertThat(project.name()).isEqualTo("My project");
        assertThat(project.description()).isEqualTo("Description");
        assertThat(project.repoUrl()).isEqualTo("https://github.com/example/project");
        assertThat(project.createdAt()).isEqualTo(project.updatedAt());
    }

    @Test
    void listReturnsOnlyProjectsOfCurrentOwner() {
        List<Project> projects = List.of(project("First"), project("Second"));
        given(projectRepository.findAllByOwnerId(OWNER_ID)).willReturn(projects);

        assertThat(projectService.list(OWNER_ID)).containsExactlyElementsOf(projects);
    }

    @Test
    void getReturnsProjectOwnedByCurrentUser() {
        Project project = project("My project");
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OWNER_ID))
                .willReturn(Optional.of(project));

        assertThat(projectService.get(OWNER_ID, PROJECT_ID)).isEqualTo(project);
    }

    @Test
    void getReturnsNotFoundForProjectOwnedByAnotherUser() {
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.get(OTHER_OWNER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);
    }

    @Test
    void updateChangesOnlySuppliedFields() {
        Project project = project("Old name");
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OWNER_ID))
                .willReturn(Optional.of(project));
        given(projectRepository.save(any(Project.class)))
                .willAnswer(invocation -> invocation.getArgument(0));

        Project updated = projectService.update(
                OWNER_ID,
                PROJECT_ID,
                "  New name  ",
                null,
                ""
        );

        assertThat(updated.name()).isEqualTo("New name");
        assertThat(updated.description()).isEqualTo(project.description());
        assertThat(updated.repoUrl()).isNull();
        assertThat(updated.createdAt()).isEqualTo(project.createdAt());
        assertThat(updated.updatedAt()).isAfterOrEqualTo(project.updatedAt());
    }

    @Test
    void updateReturnsNotFoundForProjectOwnedByAnotherUser() {
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.update(OTHER_OWNER_ID, PROJECT_ID, "New name", null, null))
                .isInstanceOf(ProjectNotFoundException.class);

        then(projectRepository).should().findByIdAndOwnerId(PROJECT_ID, OTHER_OWNER_ID);
        then(projectRepository).should(never()).save(any(Project.class));
    }

    @Test
    void deleteRemovesProjectOwnedByCurrentUser() {
        Project project = project("To delete");
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OWNER_ID))
                .willReturn(Optional.of(project));

        projectService.delete(OWNER_ID, PROJECT_ID);

        then(projectRepository).should().delete(project);
    }

    @Test
    void deleteReturnsNotFoundForProjectOwnedByAnotherUser() {
        given(projectRepository.findByIdAndOwnerId(PROJECT_ID, OTHER_OWNER_ID))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.delete(OTHER_OWNER_ID, PROJECT_ID))
                .isInstanceOf(ProjectNotFoundException.class);

        then(projectRepository).should().findByIdAndOwnerId(PROJECT_ID, OTHER_OWNER_ID);
        then(projectRepository).should(never()).delete(any(Project.class));
    }

    private static Project project(String name) {
        return new Project(
                PROJECT_ID,
                OWNER_ID,
                name,
                "Description",
                "https://github.com/example/project",
                CREATED_AT,
                CREATED_AT
        );
    }
}
