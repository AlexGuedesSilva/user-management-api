package com.alexguedes.usermanagement.application.service;

import java.util.List;

import com.alexguedes.usermanagement.api.dto.request.UserRequestDTO;
import com.alexguedes.usermanagement.api.dto.response.UserResponseDTO;

public interface IUserService {

    UserResponseDTO createUser(UserRequestDTO request);

    UserResponseDTO getUserById(Long id);

    List<UserResponseDTO> getAllUsers();

    UserResponseDTO updateUser(Long id, UserRequestDTO request);

    void deleteUser(Long id);

	UserResponseDTO register(UserRequestDTO request);
}
