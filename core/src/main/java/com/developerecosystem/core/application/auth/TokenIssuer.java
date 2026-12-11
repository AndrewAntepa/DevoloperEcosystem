package com.developerecosystem.core.application.auth;

import com.developerecosystem.core.domain.user.User;

public interface TokenIssuer {

    IssuedToken issue(User user);

    record IssuedToken(String token, long expiresInSeconds) {
    }
}
