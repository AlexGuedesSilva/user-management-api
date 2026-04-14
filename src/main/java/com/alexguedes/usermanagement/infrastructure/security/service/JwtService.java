package com.alexguedes.usermanagement.infrastructure.security.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

import com.alexguedes.usermanagement.application.port.out.AccessTokenClaims;
import com.alexguedes.usermanagement.application.port.out.TokenProvider;
import com.alexguedes.usermanagement.domain.model.User;
import com.alexguedes.usermanagement.infrastructure.config.properties.JwtProperties;

/**
 * Service responsible for handling JWT operations.
 *
 * <p>This service provides methods for:</p>
 * <ul>
 *     <li>Generating JWT tokens</li>
 *     <li>Validating tokens</li>
 *     <li>Extracting claims (email, role)</li>
 * </ul>
 *
 * <p>The tokens are signed using the HS256 algorithm.</p>
 *
 * <p>Note: In production environments, the secret key should be stored
 * in environment variables or a secure configuration service.</p>
 */
@Service
public class JwtService implements TokenProvider {

    private final Key signingKey;
    private final long jwtExpirationMs;

    public JwtService(JwtProperties jwtProperties) {
        if (jwtProperties.getSecret() == null || jwtProperties.getSecret().isBlank()) {
            throw new IllegalStateException("JWT secret must be configured");
        }

        if (jwtProperties.getSecret().length() < 32) {
            throw new IllegalStateException("JWT secret must contain at least 32 characters");
        }

        this.signingKey = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
        this.jwtExpirationMs = jwtProperties.getExpirationMs();
    }

    /**
     * Generates the signing key used for token creation and validation.
     *
     * @return cryptographic signing key
     */
    private Key getSigningKey() {
        return signingKey;
    }

    /**
     * Generates a new JWT token for an authenticated user.
     *
     * @param email user email (used as token subject)
     * @param role user role stored as a claim
     * @return signed JWT token
     */
    @Override
    public String generateAccessToken(User user) {
        Date issuedAt = new Date();

        return Jwts.builder()
                .setSubject(user.getEmail())
                .claim("role", user.getRole().name())
                .setIssuedAt(issuedAt)
                .setExpiration(new Date(issuedAt.getTime() + jwtExpirationMs))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * Validates a JWT token.
     *
     * The token is considered valid if:
     * <ul>
     *     <li>The signature is correct</li>
     *     <li>The token has not expired</li>
     *     <li>The structure is valid</li>
     * </ul>
     *
     * @param token JWT token
     * @return claims when valid, empty otherwise
     */
    @Override
    public Optional<AccessTokenClaims> parseAccessToken(String token) {
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            Date issuedAt = claims.getIssuedAt();
            if (issuedAt == null) {
                return Optional.empty();
            }

            return Optional.of(new AccessTokenClaims(
                    claims.getSubject(),
                    claims.get("role", String.class),
                    issuedAt.toInstant()
            ));

        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
