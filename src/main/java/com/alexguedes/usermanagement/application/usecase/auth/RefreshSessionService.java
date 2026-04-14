package com.alexguedes.usermanagement.application.usecase.auth;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alexguedes.usermanagement.api.exception.InvalidRefreshTokenException;
import com.alexguedes.usermanagement.api.exception.RefreshTokenReuseDetectedException;
import com.alexguedes.usermanagement.api.exception.RefreshTokenExpiredException;
import com.alexguedes.usermanagement.api.exception.UserInactiveException;
import com.alexguedes.usermanagement.application.port.in.auth.RefreshSessionUseCase;
import com.alexguedes.usermanagement.application.port.in.auth.command.RefreshSessionCommand;
import com.alexguedes.usermanagement.application.port.in.auth.result.SessionTokens;
import com.alexguedes.usermanagement.application.port.out.RefreshTokenGateway;
import com.alexguedes.usermanagement.application.port.out.SecurityAuditPort;
import com.alexguedes.usermanagement.application.port.out.TokenProvider;
import com.alexguedes.usermanagement.domain.model.RefreshToken;
import com.alexguedes.usermanagement.domain.model.User;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RefreshSessionService implements RefreshSessionUseCase {

    private final RefreshTokenGateway refreshTokenGateway;
    private final TokenProvider tokenProvider;
    private final RefreshTokenIssuer refreshTokenIssuer;
    private final SecurityAuditPort securityAuditPort;

    @Override
    @Transactional
    public SessionTokens refresh(RefreshSessionCommand command) {
        RefreshToken currentToken = refreshTokenGateway.findByToken(command.refreshToken())
                .orElseThrow(InvalidRefreshTokenException::new);

        if (currentToken.getExpiration().isBefore(Instant.now())) {
            throw new RefreshTokenExpiredException();
        }

        if (currentToken.isRevoked()) {
            handleRefreshTokenReuse(currentToken, command);
        }

        User user = currentToken.getUser();

        if (!user.isActive()) {
            securityAuditPort.inactiveUserAttempt(command.ip(), command.userAgent(), user.getEmail());
            throw new UserInactiveException();
        }

        currentToken.setRevoked(true);
        refreshTokenGateway.save(currentToken);

        IssuedRefreshToken newToken = refreshTokenIssuer.issueFor(user, command.ip(), command.userAgent());
        String accessToken = tokenProvider.generateAccessToken(user);

        return new SessionTokens(accessToken, newToken.rawToken(), "Bearer");
    }

    private void handleRefreshTokenReuse(RefreshToken currentToken, RefreshSessionCommand command) {
        User user = currentToken.getUser();

        if (user != null && user.getId() != null) {
            List<RefreshToken> activeTokens = refreshTokenGateway.findActiveTokensByUserId(user.getId());
            activeTokens.forEach(token -> token.setRevoked(true));
            refreshTokenGateway.saveAll(activeTokens);
        }

        securityAuditPort.refreshTokenReuseDetected(
                command.ip(),
                command.userAgent(),
                command.refreshToken()
        );

        throw new RefreshTokenReuseDetectedException();
    }
}
