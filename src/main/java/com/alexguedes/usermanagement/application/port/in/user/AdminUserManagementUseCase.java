package com.alexguedes.usermanagement.application.port.in.user;

import java.util.List;

import com.alexguedes.usermanagement.api.dto.request.UserRequestDTO;
import com.alexguedes.usermanagement.api.dto.response.UserResponseDTO;

public interface AdminUserManagementUseCase {

    UserResponseDTO createUser(UserRequestDTO request);

    UserResponseDTO getUserById(Long id);

    List<UserResponseDTO> getAllUsers();

    UserResponseDTO updateUser(Long id, UserRequestDTO request);

    void deleteUser(Long id);
}
