package com.alexguedes.usermanagement.application.service.impl;

import com.alexguedes.usermanagement.api.dto.request.AuthRequestDTO;
import com.alexguedes.usermanagement.api.dto.response.AuthResponseDTO;
import com.alexguedes.usermanagement.application.port.in.auth.AuthenticateUserUseCase;
import com.alexguedes.usermanagement.application.port.in.auth.LogoutUseCase;
import com.alexguedes.usermanagement.application.port.in.auth.RefreshSessionUseCase;
import com.alexguedes.usermanagement.application.port.in.auth.command.AuthenticateUserCommand;
import com.alexguedes.usermanagement.application.port.in.auth.command.LogoutCommand;
import com.alexguedes.usermanagement.application.port.in.auth.command.RefreshSessionCommand;
import com.alexguedes.usermanagement.application.port.in.auth.result.SessionTokens;
import com.alexguedes.usermanagement.application.service.IAuthService;

import lombok.RequiredArgsConstructor;

@Deprecated(forRemoval = true)
@RequiredArgsConstructor
public class AuthService implements IAuthService {

    private final AuthenticateUserUseCase authenticateUserUseCase;
    private final RefreshSessionUseCase refreshSessionUseCase;
    private final LogoutUseCase logoutUseCase;

    @Override
    public AuthResponseDTO login(AuthRequestDTO request, String ip, String userAgent) {
        return toResponse(authenticateUserUseCase.authenticate(
                new AuthenticateUserCommand(request.getEmail(), request.getPassword(), ip, userAgent)
        ));
    }

    @Override
    public AuthResponseDTO refreshToken(String refreshToken, String ip, String userAgent) {
        return toResponse(refreshSessionUseCase.refresh(
                new RefreshSessionCommand(refreshToken, ip, userAgent)
        ));
    }

    @Override
    public void logout(String refreshToken) {
        logoutUseCase.logout(new LogoutCommand(refreshToken));
    }

    private AuthResponseDTO toResponse(SessionTokens tokens) {
        AuthResponseDTO response = new AuthResponseDTO();
        response.setAccessToken(tokens.accessToken());
        response.setRefreshToken(tokens.refreshToken());
        response.setTokenType(tokens.tokenType());
        return response;
    }
}
