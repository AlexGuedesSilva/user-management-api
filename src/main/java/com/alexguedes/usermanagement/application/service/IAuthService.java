package com.alexguedes.usermanagement.application.service;

import com.alexguedes.usermanagement.api.dto.request.AuthRequestDTO;
import com.alexguedes.usermanagement.api.dto.response.AuthResponseDTO;

public interface IAuthService {
    AuthResponseDTO login(AuthRequestDTO request, String ip, String userAgent);
    AuthResponseDTO refreshToken(String refreshToken, String ip, String userAgent);
    void logout(String refreshToken);
}
