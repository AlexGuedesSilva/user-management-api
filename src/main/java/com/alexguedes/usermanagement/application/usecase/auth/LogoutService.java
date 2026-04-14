package com.alexguedes.usermanagement.application.usecase.auth;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.alexguedes.usermanagement.application.port.in.auth.LogoutUseCase;
import com.alexguedes.usermanagement.application.port.in.auth.command.LogoutCommand;
import com.alexguedes.usermanagement.application.port.out.RefreshTokenGateway;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LogoutService implements LogoutUseCase {

    private final RefreshTokenGateway refreshTokenGateway;

    @Override
    @Transactional
    public void logout(LogoutCommand command) {
        refreshTokenGateway.findByToken(command.refreshToken())
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenGateway.save(token);
                });
    }
}
