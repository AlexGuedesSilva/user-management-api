package com.alexguedes.usermanagement.application.port.out;

import java.time.Instant;

public record AccessTokenClaims(
        String email,
        String role,
        Instant issuedAt
) {
}
