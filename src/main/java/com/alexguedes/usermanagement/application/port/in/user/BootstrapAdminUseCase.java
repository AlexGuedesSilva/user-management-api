package com.alexguedes.usermanagement.application.port.in.user;

import com.alexguedes.usermanagement.api.dto.request.BootstrapAdminRequestDTO;
import com.alexguedes.usermanagement.api.dto.response.UserResponseDTO;

public interface BootstrapAdminUseCase {

    UserResponseDTO bootstrapAdmin(BootstrapAdminRequestDTO request);
}
