package com.developerecosystem.core.api.auth;

import com.developerecosystem.core.application.auth.AuthService;
import com.developerecosystem.core.application.auth.TokenIssuer;
import com.developerecosystem.core.domain.user.User;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        User user = authService.register(request.email(), request.password());
        return UserResponse.from(user);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        TokenIssuer.IssuedToken token = authService.login(request.email(), request.password());
        return AuthResponse.from(token);
    }

    @GetMapping("/me")
    public UserResponse me(Authentication authentication) {
        User user = authService.getCurrentUser(UUID.fromString(authentication.getName()));
        return UserResponse.from(user);
    }
}
