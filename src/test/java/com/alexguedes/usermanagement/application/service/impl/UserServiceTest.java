package com.alexguedes.usermanagement.application.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import com.alexguedes.usermanagement.api.dto.request.BootstrapAdminRequestDTO;
import com.alexguedes.usermanagement.api.dto.request.UserRequestDTO;
import com.alexguedes.usermanagement.api.exception.BusinessException;
import com.alexguedes.usermanagement.application.port.out.PasswordHasher;
import com.alexguedes.usermanagement.application.port.out.RefreshTokenGateway;
import com.alexguedes.usermanagement.application.port.out.UserGateway;
import com.alexguedes.usermanagement.domain.enums.Role;
import com.alexguedes.usermanagement.domain.model.RefreshToken;
import com.alexguedes.usermanagement.domain.model.User;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserGateway userGateway;

    @Mock
    private PasswordHasher passwordHasher;

    @Mock
    private RefreshTokenGateway refreshTokenGateway;

    @InjectMocks
    private UserService userService;

    @Test
    void updateUserShouldPersistUpdatedEmail() {
        User existingUser = User.builder()
                .id(1L)
                .email("old@example.com")
                .password("encoded-old")
                .role(Role.ROLE_USER)
                .active(true)
                .build();

        UserRequestDTO request = new UserRequestDTO();
        request.setEmail("new@example.com");
        request.setPassword("new-password");
        request.setRole("ROLE_ADMIN");

        when(userGateway.findById(1L)).thenReturn(Optional.of(existingUser));
        when(userGateway.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordHasher.hash("new-password")).thenReturn("encoded-new");
        when(userGateway.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        userService.updateUser(1L, request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userGateway).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("new@example.com", savedUser.getEmail());
        assertEquals(Role.ROLE_ADMIN, savedUser.getRole());
        assertEquals("encoded-new", savedUser.getPassword());
    }

    @Test
    void bootstrapAdminShouldCreateActiveAdminUser() {
        BootstrapAdminRequestDTO request = new BootstrapAdminRequestDTO();
        request.setEmail("admin@example.com");
        request.setPassword("secret123");

        when(userGateway.count()).thenReturn(0L);
        when(userGateway.existsByEmail("admin@example.com")).thenReturn(false);
        when(passwordHasher.hash("secret123")).thenReturn("encoded-secret");
        when(userGateway.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = userService.bootstrapAdmin(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userGateway).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals(Role.ROLE_ADMIN, savedUser.getRole());
        assertTrue(savedUser.isActive());
        assertEquals("admin@example.com", response.getEmail());
        assertTrue(response.isActive());
    }

    @Test
    void createUserShouldRejectInvalidRole() {
        UserRequestDTO request = new UserRequestDTO();
        request.setEmail("user@example.com");
        request.setPassword("secret123");
        request.setRole("ADMIN");

        when(userGateway.existsByEmail("user@example.com")).thenReturn(false);

        assertThrows(BusinessException.class, () -> userService.createUser(request));
    }

    @Test
    void updateUserShouldKeepPasswordWhenRequestDoesNotProvideOne() {
        User existingUser = User.builder()
                .id(1L)
                .email("old@example.com")
                .password("encoded-old")
                .role(Role.ROLE_USER)
                .active(true)
                .build();

        UserRequestDTO request = new UserRequestDTO();
        request.setEmail("old@example.com");
        request.setRole("ROLE_ADMIN");

        when(userGateway.findById(1L)).thenReturn(Optional.of(existingUser));
        when(userGateway.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = userService.updateUser(1L, request);

        verify(passwordHasher, never()).hash(any());
        assertEquals("encoded-old", existingUser.getPassword());
        assertEquals("ROLE_ADMIN", response.getRole());
    }

    @Test
    void updateUserShouldRevokeActiveRefreshTokensWhenPasswordChanges() {
        User existingUser = User.builder()
                .id(10L)
                .email("admin@example.com")
                .password("encoded-old")
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();

        UserRequestDTO request = new UserRequestDTO();
        request.setEmail("admin@example.com");
        request.setPassword("new-secret");
        request.setRole("ROLE_ADMIN");

        RefreshToken activeToken = RefreshToken.builder()
                .id(1L)
                .revoked(false)
                .user(existingUser)
                .build();

        when(userGateway.findById(10L)).thenReturn(Optional.of(existingUser));
        when(passwordHasher.hash("new-secret")).thenReturn("encoded-new");
        when(refreshTokenGateway.findActiveTokensByUserId(10L)).thenReturn(List.of(activeToken));
        when(userGateway.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        userService.updateUser(10L, request);

        assertTrue(activeToken.isRevoked());
        verify(refreshTokenGateway).saveAll(anyList());
    }

    @Test
    void deleteUserShouldRemoveRefreshTokensBeforeDeletingUser() {
        User adminUser = User.builder()
                .id(7L)
                .email("admin@example.com")
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();

        when(userGateway.findById(7L)).thenReturn(Optional.of(adminUser));
        when(userGateway.countByRole(Role.ROLE_ADMIN)).thenReturn(2L);

        userService.deleteUser(7L);

        InOrder inOrder = inOrder(refreshTokenGateway, userGateway);
        inOrder.verify(refreshTokenGateway).deleteAllByUserId(7L);
        inOrder.verify(userGateway).deleteById(7L);
    }

    @Test
    void deleteUserShouldRejectDeletingLastAdministrator() {
        User adminUser = User.builder()
                .id(7L)
                .email("admin@example.com")
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();

        when(userGateway.findById(7L)).thenReturn(Optional.of(adminUser));
        when(userGateway.countByRole(Role.ROLE_ADMIN)).thenReturn(1L);

        assertThrows(BusinessException.class, () -> userService.deleteUser(7L));

        verify(refreshTokenGateway, never()).deleteAllByUserId(7L);
        verify(userGateway, never()).deleteById(7L);
    }

    @Test
    void updateUserShouldRejectRemovingRoleFromLastAdministrator() {
        User existingUser = User.builder()
                .id(1L)
                .email("admin@example.com")
                .password("encoded-old")
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();

        UserRequestDTO request = new UserRequestDTO();
        request.setEmail("admin@example.com");
        request.setRole("ROLE_USER");

        when(userGateway.findById(1L)).thenReturn(Optional.of(existingUser));
        when(userGateway.countByRole(Role.ROLE_ADMIN)).thenReturn(1L);

        assertThrows(BusinessException.class, () -> userService.updateUser(1L, request));

        verify(userGateway, never()).save(any(User.class));
    }
}
