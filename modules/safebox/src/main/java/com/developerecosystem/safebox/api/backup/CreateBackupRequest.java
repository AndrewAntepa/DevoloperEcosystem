package com.developerecosystem.safebox.api.backup;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateBackupRequest(
        UUID projectId,

        @NotBlank(message = "label must not be blank")
        @Size(max = 255, message = "label must not exceed 255 characters")
        String label,

        @NotBlank(message = "storagePath must not be blank")
        @Size(max = 1024, message = "storagePath must not exceed 1024 characters")
        String storagePath,

        @NotBlank(message = "checksumSha256 must not be blank")
        @Pattern(
                regexp = "[a-fA-F0-9]{64}",
                message = "checksumSha256 must be a 64-character SHA-256 hex string"
        )
        String checksumSha256
) {
}
