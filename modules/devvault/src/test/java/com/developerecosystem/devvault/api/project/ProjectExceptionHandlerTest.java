package com.developerecosystem.devvault.api.project;

import static org.assertj.core.api.Assertions.assertThat;

import com.developerecosystem.devvault.application.project.ProjectNotFoundException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

class ProjectExceptionHandlerTest {

    private final ProjectExceptionHandler handler = new ProjectExceptionHandler();

    @Test
    void mapsProjectNotFoundTo404ProblemDetail() {
        ProblemDetail problem = handler.handleProjectNotFound(
                new ProjectNotFoundException(UUID.randomUUID())
        );

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(problem.getTitle()).isEqualTo("Project not found");
    }
}
