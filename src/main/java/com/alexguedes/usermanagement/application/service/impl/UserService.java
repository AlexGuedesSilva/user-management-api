package com.alexguedes.usermanagement.application.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.alexguedes.usermanagement.api.dto.request.BootstrapAdminRequestDTO;
import com.alexguedes.usermanagement.api.dto.request.UserRequestDTO;
import com.alexguedes.usermanagement.api.dto.response.UserResponseDTO;
import com.alexguedes.usermanagement.api.exception.BusinessException;
import com.alexguedes.usermanagement.api.exception.ResourceNotFoundException;
import com.alexguedes.usermanagement.application.port.in.user.AdminUserManagementUseCase;
import com.alexguedes.usermanagement.application.port.in.user.BootstrapAdminUseCase;
import com.alexguedes.usermanagement.application.port.out.PasswordHasher;
import com.alexguedes.usermanagement.application.port.out.RefreshTokenGateway;
import com.alexguedes.usermanagement.application.port.out.UserGateway;
import com.alexguedes.usermanagement.domain.enums.Role;
import com.alexguedes.usermanagement.domain.model.RefreshToken;
import com.alexguedes.usermanagement.domain.model.User;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserService implements AdminUserManagementUseCase, BootstrapAdminUseCase {

    private final UserGateway userGateway;
    private final PasswordHasher passwordHasher;
    private final RefreshTokenGateway refreshTokenGateway;

    @Override
    @Transactional
    public UserResponseDTO createUser(UserRequestDTO request) {
        validateRequiredPassword(request.getPassword());

        if (userGateway.existsByEmail(request.getEmail())) {
            throw new BusinessException("Email already exists");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPassword(passwordHasher.hash(request.getPassword()));
        user.setRole(parseRole(request.getRole()));
        user.setActive(true);
        user.setPasswordChangedAt(Instant.now());

        return toResponse(userGateway.save(user));
    }

    @Override
    public UserResponseDTO getUserById(Long id) {
        return userGateway.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    @Override
    public List<UserResponseDTO> getAllUsers() {
        return userGateway.findAll()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public UserResponseDTO updateUser(Long id, UserRequestDTO request) {
        User user = userGateway.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!user.getEmail().equals(request.getEmail())
                && userGateway.existsByEmail(request.getEmail())) {

            throw new BusinessException("Email already in use");
        }

        user.setEmail(request.getEmail());
        ensureAtLeastOneAdminRemainsOnRoleChange(user, request.getRole());
        user.setRole(parseRole(request.getRole()));

        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPassword(passwordHasher.hash(request.getPassword()));
            user.setPasswordChangedAt(Instant.now());
            revokeActiveSessions(user);
        }

        return toResponse(userGateway.save(user));
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        User user = userGateway.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        ensureAtLeastOneAdminRemainsOnDelete(user);

        refreshTokenGateway.deleteAllByUserId(id);
        userGateway.deleteById(id);
    }

    private UserResponseDTO toResponse(User user) {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(user.getId());
        dto.setEmail(user.getEmail());
        dto.setRole(user.getRole().name());
        dto.setActive(user.isActive());
        return dto;
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public UserResponseDTO bootstrapAdmin(BootstrapAdminRequestDTO request) {
        validateRequiredPassword(request.getPassword());

        if (userGateway.count() > 0) {
            throw new BusinessException("Bootstrap already completed");
        }

        if (userGateway.existsByEmail(request.getEmail())) {
            throw new BusinessException("Email already registered");
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordHasher.hash(request.getPassword()))
                .role(Role.ROLE_ADMIN)
                .active(true)
                .passwordChangedAt(Instant.now())
                .build();

        userGateway.save(user);

        return toResponse(user);
    }

    private Role parseRole(String role) {
        try {
            return Role.valueOf(role);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Invalid role. Use ROLE_USER or ROLE_ADMIN");
        }
    }

    private void validateRequiredPassword(String password) {
        if (password == null || password.isBlank()) {
            throw new BusinessException("Password is required");
        }
    }

    private void ensureAtLeastOneAdminRemainsOnDelete(User user) {
        if (user.getRole() == Role.ROLE_ADMIN && userGateway.countByRole(Role.ROLE_ADMIN) <= 1) {
            throw new BusinessException("Cannot delete the last administrator");
        }
    }

    private void ensureAtLeastOneAdminRemainsOnRoleChange(User user, String requestedRole) {
        if (user.getRole() != Role.ROLE_ADMIN) {
            return;
        }

        Role nextRole = parseRole(requestedRole);
        if (nextRole == Role.ROLE_ADMIN) {
            return;
        }

        if (userGateway.countByRole(Role.ROLE_ADMIN) <= 1) {
            throw new BusinessException("Cannot remove administrator role from the last administrator");
        }
    }

    private void revokeActiveSessions(User user) {
        if (user.getId() == null) {
            return;
        }

        List<RefreshToken> activeTokens = refreshTokenGateway.findActiveTokensByUserId(user.getId());
        activeTokens.forEach(token -> token.setRevoked(true));
        refreshTokenGateway.saveAll(activeTokens);
    }
}
