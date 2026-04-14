package com.alexguedes.usermanagement.application.port.in.auth.result;

public record SessionTokens(
        String accessToken,
        String refreshToken,
        String tokenType) {
}
