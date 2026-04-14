package com.alexguedes.usermanagement.application.port.in.auth.command;

public record RefreshSessionCommand(
        String refreshToken,
        String ip,
        String userAgent) {
}
