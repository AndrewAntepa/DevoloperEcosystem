package com.developerecosystem.core.application.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.developerecosystem.core.domain.user.EmailAlreadyExistsException;
import com.developerecosystem.core.domain.user.Role;
import com.developerecosystem.core.domain.user.User;
import com.developerecosystem.core.domain.user.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL = "user@example.com";
    private static final String RAW_PASSWORD = "password123";
    private static final String PASSWORD_HASH = "$2a$10$hash";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenIssuer tokenIssuer;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerNormalizesEmailHashesPasswordAndAssignsUserRole() {
        given(userRepository.existsByEmail(EMAIL)).willReturn(false);
        given(passwordEncoder.encode(RAW_PASSWORD)).willReturn(PASSWORD_HASH);
        given(userRepository.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));

        User registered = authService.register("  User@Example.COM ", RAW_PASSWORD);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        then(userRepository).should().save(captor.capture());
        User saved = captor.getValue();

        assertThat(registered.email()).isEqualTo(EMAIL);
        assertThat(registered.passwordHash()).isEqualTo(PASSWORD_HASH);
        assertThat(registered.role()).isEqualTo(Role.USER);
        assertThat(saved).isEqualTo(registered);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        given(userRepository.existsByEmail(EMAIL)).willReturn(true);

        assertThatThrownBy(() -> authService.register(EMAIL, RAW_PASSWORD))
                .isInstanceOf(EmailAlreadyExistsException.class);

        then(userRepository).shouldHaveNoMoreInteractions();
    }

    @Test
    void loginReturnsIssuedTokenForValidCredentials() {
        User user = existingUser();
        TokenIssuer.IssuedToken expected = new TokenIssuer.IssuedToken("jwt-token", 3600);
        given(userRepository.findByEmail(EMAIL)).willReturn(Optional.of(user));
        given(passwordEncoder.matches(RAW_PASSWORD, PASSWORD_HASH)).willReturn(true);
        given(tokenIssuer.issue(user)).willReturn(expected);

        TokenIssuer.IssuedToken actual = authService.login("USER@example.com", RAW_PASSWORD);

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    void loginRejectsUnknownEmail() {
        given(userRepository.findByEmail(EMAIL)).willReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(EMAIL, RAW_PASSWORD))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = existingUser();
        given(userRepository.findByEmail(EMAIL)).willReturn(Optional.of(user));
        given(passwordEncoder.matches(RAW_PASSWORD, PASSWORD_HASH)).willReturn(false);

        assertThatThrownBy(() -> authService.login(EMAIL, RAW_PASSWORD))
                .isInstanceOf(InvalidCredentialsException.class);

        then(tokenIssuer).shouldHaveNoInteractions();
    }

    @Test
    void getCurrentUserReturnsExistingUser() {
        User user = existingUser();
        given(userRepository.findById(user.id())).willReturn(Optional.of(user));

        assertThat(authService.getCurrentUser(user.id())).isEqualTo(user);
    }

    @Test
    void getCurrentUserRejectsUnknownId() {
        UUID userId = UUID.randomUUID();
        given(userRepository.findById(userId)).willReturn(Optional.empty());

        assertThatThrownBy(() -> authService.getCurrentUser(userId))
                .isInstanceOf(UserNotFoundException.class);
    }

    private static User existingUser() {
        return new User(
                UUID.randomUUID(),
                EMAIL,
                PASSWORD_HASH,
                Role.USER,
                Instant.parse("2026-01-01T00:00:00Z")
        );
    }
}
