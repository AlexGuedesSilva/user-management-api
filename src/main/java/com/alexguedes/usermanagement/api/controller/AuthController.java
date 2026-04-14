package com.alexguedes.usermanagement.api.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.alexguedes.usermanagement.api.dto.request.AuthRequestDTO;
import com.alexguedes.usermanagement.api.dto.request.RefreshTokenRequestDTO;
import com.alexguedes.usermanagement.api.dto.response.AuthResponseDTO;
import com.alexguedes.usermanagement.application.port.in.auth.AuthenticateUserUseCase;
import com.alexguedes.usermanagement.application.port.in.auth.LogoutUseCase;
import com.alexguedes.usermanagement.application.port.in.auth.RefreshSessionUseCase;
import com.alexguedes.usermanagement.application.port.in.auth.command.AuthenticateUserCommand;
import com.alexguedes.usermanagement.application.port.in.auth.command.LogoutCommand;
import com.alexguedes.usermanagement.application.port.in.auth.command.RefreshSessionCommand;
import com.alexguedes.usermanagement.application.port.in.auth.result.SessionTokens;
import com.alexguedes.usermanagement.infrastructure.security.util.ClientIpService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticateUserUseCase authenticateUserUseCase;
    private final RefreshSessionUseCase refreshSessionUseCase;
    private final LogoutUseCase logoutUseCase;
    private final ClientIpService clientIpService;
    
    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@Valid @RequestBody AuthRequestDTO request, HttpServletRequest httpRequest) {
        String ip = clientIpService.getClientIp(httpRequest);
        String userAgent = clientIpService.getUserAgent(httpRequest);

        SessionTokens tokens = authenticateUserUseCase.authenticate(
                new AuthenticateUserCommand(
                        request.getEmail(),
                        request.getPassword(),
                        ip,
                        userAgent
                )
        );

        return ResponseEntity.ok(toResponse(tokens));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponseDTO> refresh(
            @Valid @RequestBody RefreshTokenRequestDTO requestBody,
            HttpServletRequest request) {

        String ip = clientIpService.getClientIp(request);
        String userAgent = clientIpService.getUserAgent(request);

        SessionTokens tokens = refreshSessionUseCase.refresh(
                new RefreshSessionCommand(
                        requestBody.getRefreshToken(),
                        ip,
                        userAgent
                )
        );

        return ResponseEntity.ok(toResponse(tokens));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequestDTO requestBody) {
        logoutUseCase.logout(new LogoutCommand(requestBody.getRefreshToken()));
        return ResponseEntity.noContent().build();
    }

    private AuthResponseDTO toResponse(SessionTokens tokens) {
        AuthResponseDTO response = new AuthResponseDTO();
        response.setAccessToken(tokens.accessToken());
        response.setRefreshToken(tokens.refreshToken());
        response.setTokenType(tokens.tokenType());
        return response;
    }
}
