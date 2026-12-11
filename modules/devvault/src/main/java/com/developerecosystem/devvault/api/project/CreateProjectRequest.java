package com.developerecosystem.devvault.api.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProjectRequest(
        @NotBlank(message = "name must not be blank")
        @Size(max = 255, message = "name must not exceed 255 characters")
        String name,

        @Size(max = 4000, message = "description must not exceed 4000 characters")
        String description,

        @Size(max = 2048, message = "repoUrl must not exceed 2048 characters")
        String repoUrl
) {
}
