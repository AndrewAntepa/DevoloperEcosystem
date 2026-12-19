package com.developerecosystem.safebox.api.release;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateReleaseRequest(
        @NotBlank(message = "version must not be blank")
        @Size(max = 100, message = "version must not exceed 100 characters")
        String version,

        UUID projectId,

        UUID backupId,

        @Size(max = 10000, message = "summary must not exceed 10000 characters")
        String summary,

        @Size(max = 10000, message = "newFeatures must not exceed 10000 characters")
        String newFeatures,

        @Size(max = 10000, message = "bugFixes must not exceed 10000 characters")
        String bugFixes,

        @Size(max = 10000, message = "knownIssues must not exceed 10000 characters")
        String knownIssues
) {
}
