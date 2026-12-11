package com.developerecosystem.core.api.auth;

import com.developerecosystem.core.domain.user.Role;
import com.developerecosystem.core.domain.user.User;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(UUID id, String email, Role role, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.id(), user.email(), user.role(), user.createdAt());
    }
}
