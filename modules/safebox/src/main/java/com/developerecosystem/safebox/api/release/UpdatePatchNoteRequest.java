package com.developerecosystem.safebox.api.release;

import jakarta.validation.constraints.Size;

public record UpdatePatchNoteRequest(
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
