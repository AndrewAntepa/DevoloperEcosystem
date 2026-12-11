package com.developerecosystem.core.api.auth;

import com.developerecosystem.core.application.auth.TokenIssuer;

public record AuthResponse(String accessToken, String tokenType, long expiresInSeconds) {

    public static AuthResponse from(TokenIssuer.IssuedToken token) {
        return new AuthResponse(token.token(), "Bearer", token.expiresInSeconds());
    }
}
