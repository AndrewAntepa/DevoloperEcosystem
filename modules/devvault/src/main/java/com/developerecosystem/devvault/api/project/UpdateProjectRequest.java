package com.developerecosystem.devvault.api.project;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProjectRequest(
        @Size(max = 255, message = "name must not exceed 255 characters")
        @Pattern(regexp = ".*\\S.*", message = "name must not be blank")
        String name,

        @Size(max = 4000, message = "description must not exceed 4000 characters")
        String description,

        @Size(max = 2048, message = "repoUrl must not exceed 2048 characters")
        String repoUrl
) {
}
