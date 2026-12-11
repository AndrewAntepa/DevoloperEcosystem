package com.developerecosystem.devvault.api.project;

import com.developerecosystem.devvault.domain.project.Project;
import java.time.Instant;
import java.util.UUID;

public record ProjectResponse(
        UUID id,
        UUID ownerId,
        String name,
        String description,
        String repoUrl,
        Instant createdAt,
        Instant updatedAt
) {

    public static ProjectResponse from(Project project) {
        return new ProjectResponse(
                project.id(),
                project.ownerId(),
                project.name(),
                project.description(),
                project.repoUrl(),
                project.createdAt(),
                project.updatedAt()
        );
    }
}
