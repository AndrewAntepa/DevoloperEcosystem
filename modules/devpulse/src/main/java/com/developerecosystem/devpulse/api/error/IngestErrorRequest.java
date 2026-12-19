package com.developerecosystem.devpulse.api.error;

import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record IngestErrorRequest(
        @NotNull(message = "level must not be null")
        ErrorLevel level,

        @NotBlank(message = "message must not be blank")
        @Size(max = 1000, message = "message must not exceed 1000 characters")
        String message,

        @Size(max = 10000, message = "stackTrace must not exceed 10000 characters")
        String stackTrace,

        Instant occurredAt
) {
}
