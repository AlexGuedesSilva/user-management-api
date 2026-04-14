package com.alexguedes.usermanagement.application.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.alexguedes.usermanagement.api.exception.InvalidCredentialsException;
import com.alexguedes.usermanagement.application.port.in.auth.command.AuthenticateUserCommand;
import com.alexguedes.usermanagement.application.port.out.LoginProtectionPort;
import com.alexguedes.usermanagement.application.port.out.PasswordHasher;
import com.alexguedes.usermanagement.application.port.out.SecurityAuditPort;
import com.alexguedes.usermanagement.application.port.out.TokenProvider;
import com.alexguedes.usermanagement.application.port.out.UserGateway;
import com.alexguedes.usermanagement.application.usecase.auth.AuthenticateUserService;
import com.alexguedes.usermanagement.application.usecase.auth.IssuedRefreshToken;
import com.alexguedes.usermanagement.application.usecase.auth.RefreshTokenIssuer;
import com.alexguedes.usermanagement.domain.enums.Role;
import com.alexguedes.usermanagement.domain.model.RefreshToken;
import com.alexguedes.usermanagement.domain.model.User;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private LoginProtectionPort loginProtectionPort;

    @Mock
    private UserGateway userGateway;

    @Mock
    private PasswordHasher passwordHasher;

    @Mock
    private TokenProvider tokenProvider;

    @Mock
    private SecurityAuditPort securityAuditPort;

    @Mock
    private RefreshTokenIssuer refreshTokenIssuer;

    @InjectMocks
    private AuthenticateUserService authenticateUserService;

    @Test
    void loginShouldCountAttemptWhenUserDoesNotExist() {
        AuthenticateUserCommand command = new AuthenticateUserCommand(
                "missing@example.com",
                "secret123",
                "127.0.0.1",
                "JUnit"
        );

        when(loginProtectionPort.isBlocked("127.0.0.1")).thenReturn(false);
        when(userGateway.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authenticateUserService.authenticate(command));

        verify(loginProtectionPort).onLoginFailed("127.0.0.1");
        verify(securityAuditPort).loginFailed("127.0.0.1", "JUnit", "missing@example.com");
        verifyNoInteractions(tokenProvider, refreshTokenIssuer, passwordHasher);
    }

    @Test
    void loginShouldRegisterBlockedAuditWhenFailureTriggersBlock() {
        AuthenticateUserCommand command = new AuthenticateUserCommand(
                "missing@example.com",
                "secret123",
                "127.0.0.1",
                "JUnit"
        );

        when(loginProtectionPort.isBlocked("127.0.0.1")).thenReturn(false, true);
        when(userGateway.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(InvalidCredentialsException.class,
                () -> authenticateUserService.authenticate(command));

        verify(securityAuditPort).loginFailed("127.0.0.1", "JUnit", "missing@example.com");
        verify(loginProtectionPort).onLoginFailed("127.0.0.1");
        verify(securityAuditPort).loginBlocked("127.0.0.1", "JUnit", "missing@example.com");
        verify(loginProtectionPort, times(2)).isBlocked("127.0.0.1");
    }

    @Test
    void loginShouldReturnTokensWhenCredentialsAreValid() {
        AuthenticateUserCommand command = new AuthenticateUserCommand(
                "admin@example.com",
                "secret123",
                "127.0.0.1",
                "JUnit"
        );

        User user = User.builder()
                .id(1L)
                .email("admin@example.com")
                .password("encoded-password")
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();

        RefreshToken refreshToken = RefreshToken.builder()
                .tokenHash("hashed-refresh-token")
                .user(user)
                .build();

        when(loginProtectionPort.isBlocked("127.0.0.1")).thenReturn(false);
        when(userGateway.findByEmail("admin@example.com")).thenReturn(Optional.of(user));
        when(passwordHasher.matches("secret123", "encoded-password")).thenReturn(true);
        when(tokenProvider.generateAccessToken(user)).thenReturn("access-token");
        when(refreshTokenIssuer.issueFor(user, "127.0.0.1", "JUnit"))
                .thenReturn(new IssuedRefreshToken("refresh-token", refreshToken));

        var result = authenticateUserService.authenticate(command);

        verify(loginProtectionPort).onLoginSucceeded("127.0.0.1");
        verify(securityAuditPort).loginSuccess("127.0.0.1", "JUnit", "admin@example.com");
        assertEquals("access-token", result.accessToken());
        assertEquals("refresh-token", result.refreshToken());
        assertEquals("Bearer", result.tokenType());
    }
}
