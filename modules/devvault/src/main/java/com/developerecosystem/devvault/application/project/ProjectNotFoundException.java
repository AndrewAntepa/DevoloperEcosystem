package com.developerecosystem.devvault.application.project;

import java.util.UUID;

public class ProjectNotFoundException extends RuntimeException {

    public ProjectNotFoundException(UUID projectId) {
        super("Project with id '%s' was not found".formatted(projectId));
    }
}
