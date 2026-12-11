package com.developerecosystem.appdock.api.server;

import com.developerecosystem.appdock.domain.server.Environment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateServerRequest(
        @NotBlank(message = "name must not be blank")
        @Size(max = 255, message = "name must not exceed 255 characters")
        String name,

        @NotBlank(message = "host must not be blank")
        @Size(max = 255, message = "host must not exceed 255 characters")
        String host,

        @NotNull(message = "environment must not be null")
        Environment environment
) {
}
