package com.alexguedes.usermanagement.application.usecase.auth;

import java.time.Instant;
import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.stereotype.Component;

import com.alexguedes.usermanagement.application.port.out.RefreshTokenGateway;
import com.alexguedes.usermanagement.domain.model.RefreshToken;
import com.alexguedes.usermanagement.domain.model.User;
import com.alexguedes.usermanagement.infrastructure.config.properties.AuthProperties;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class RefreshTokenIssuer {

    private final RefreshTokenGateway refreshTokenGateway;
    private final AuthProperties authProperties;
    private final RefreshTokenHasher refreshTokenHasher;
    private final SecureRandom secureRandom = new SecureRandom();

    public IssuedRefreshToken issueFor(User user, String ip, String userAgent) {
        String rawToken = generateRawToken();

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(refreshTokenHasher.hash(rawToken));
        token.setIpAddress(ip);
        token.setUserAgent(userAgent);
        token.setExpiration(Instant.now().plus(authProperties.getRefreshTokenTtl()));

        RefreshToken persistedToken = refreshTokenGateway.save(token);
        return new IssuedRefreshToken(rawToken, persistedToken);
    }

    private String generateRawToken() {
        byte[] randomBytes = new byte[32];
        secureRandom.nextBytes(randomBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
    }
}
