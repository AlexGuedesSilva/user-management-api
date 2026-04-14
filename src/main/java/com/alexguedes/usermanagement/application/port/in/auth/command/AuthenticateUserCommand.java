package com.alexguedes.usermanagement.application.port.in.auth.command;

public record AuthenticateUserCommand(
        String email,
        String password,
        String ip,
        String userAgent) {
}
