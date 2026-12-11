package com.developerecosystem.core.application.auth;

import java.util.UUID;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(UUID userId) {
        super("User with id '%s' was not found".formatted(userId));
    }
}
