package com.alexguedes.usermanagement.application.port.in.user;

import com.alexguedes.usermanagement.api.dto.request.UserRequestDTO;
import com.alexguedes.usermanagement.api.dto.response.UserResponseDTO;

/**
 * Legacy bootstrap contract kept temporarily for compatibility.
 *
 * <p>The public bootstrap flow now uses {@link BootstrapAdminUseCase}
 * and the explicit endpoint {@code POST /bootstrap/admin}.</p>
 */
@Deprecated(forRemoval = true)
public interface RegisterUserUseCase {

    UserResponseDTO register(UserRequestDTO request);
}
