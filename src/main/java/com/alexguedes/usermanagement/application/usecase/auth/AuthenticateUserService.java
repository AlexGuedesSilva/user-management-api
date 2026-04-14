package com.alexguedes.usermanagement.application.usecase.auth;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alexguedes.usermanagement.api.exception.InvalidCredentialsException;
import com.alexguedes.usermanagement.api.exception.TooManyLoginAttemptsException;
import com.alexguedes.usermanagement.api.exception.UserInactiveException;
import com.alexguedes.usermanagement.application.port.in.auth.AuthenticateUserUseCase;
import com.alexguedes.usermanagement.application.port.in.auth.command.AuthenticateUserCommand;
import com.alexguedes.usermanagement.application.port.in.auth.result.SessionTokens;
import com.alexguedes.usermanagement.application.port.out.LoginProtectionPort;
import com.alexguedes.usermanagement.application.port.out.PasswordHasher;
import com.alexguedes.usermanagement.application.port.out.SecurityAuditPort;
import com.alexguedes.usermanagement.application.port.out.TokenProvider;
import com.alexguedes.usermanagement.application.port.out.UserGateway;
import com.alexguedes.usermanagement.domain.model.User;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthenticateUserService implements AuthenticateUserUseCase {

    private final LoginProtectionPort loginProtectionPort;
    private final UserGateway userGateway;
    private final PasswordHasher passwordHasher;
    private final TokenProvider tokenProvider;
    private final SecurityAuditPort securityAuditPort;
    private final RefreshTokenIssuer refreshTokenIssuer;

    @Override
    @Transactional
    public SessionTokens authenticate(AuthenticateUserCommand command) {
        if (loginProtectionPort.isBlocked(command.ip())) {
            securityAuditPort.loginBlockedAttempt(command.ip(), command.userAgent(), command.email());
            throw new TooManyLoginAttemptsException();
        }

        User user = userGateway.findByEmail(command.email())
                .orElseThrow(() -> invalidCredentials(command));

        if (!passwordHasher.matches(command.password(), user.getPassword())) {
            throw invalidCredentials(command);
        }

        if (!user.isActive()) {
            securityAuditPort.inactiveUserAttempt(command.ip(), command.userAgent(), command.email());
            throw new UserInactiveException();
        }

        user.setLastLogin(Instant.now());
        userGateway.save(user);

        loginProtectionPort.onLoginSucceeded(command.ip());
        securityAuditPort.loginSuccess(command.ip(), command.userAgent(), command.email());

        String accessToken = tokenProvider.generateAccessToken(user);
        IssuedRefreshToken refreshToken = refreshTokenIssuer.issueFor(user, command.ip(), command.userAgent());

        return new SessionTokens(accessToken, refreshToken.rawToken(), "Bearer");
    }

    private InvalidCredentialsException invalidCredentials(AuthenticateUserCommand command) {
        securityAuditPort.loginFailed(command.ip(), command.userAgent(), command.email());
        loginProtectionPort.onLoginFailed(command.ip());
        if (loginProtectionPort.isBlocked(command.ip())) {
            securityAuditPort.loginBlocked(command.ip(), command.userAgent(), command.email());
        }
        return new InvalidCredentialsException();
    }
}
