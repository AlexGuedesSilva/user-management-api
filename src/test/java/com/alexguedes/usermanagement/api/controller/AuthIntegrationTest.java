package com.alexguedes.usermanagement.api.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.alexguedes.usermanagement.domain.enums.LoginAuditEventType;
import com.alexguedes.usermanagement.domain.enums.Role;
import com.alexguedes.usermanagement.domain.model.RefreshToken;
import com.alexguedes.usermanagement.domain.model.User;
import com.alexguedes.usermanagement.infrastructure.persistence.repository.LoginAuditEventRepository;
import com.alexguedes.usermanagement.infrastructure.persistence.repository.RefreshTokenRepository;
import com.alexguedes.usermanagement.infrastructure.persistence.repository.UserRepository;
import com.alexguedes.usermanagement.infrastructure.security.service.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private LoginAuditEventRepository loginAuditEventRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        loginAuditEventRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    private RequestPostProcessor clientIp(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }

    @Test
    void bootstrapAdminShouldCreateFirstAdministratorThroughExplicitEndpoint() throws Exception {
        mockMvc.perform(post("/bootstrap/admin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "bootstrap@example.com",
                                  "password": "secret123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("bootstrap@example.com"))
                .andExpect(jsonPath("$.role").value("ROLE_ADMIN"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void loginShouldReturnTokensForActiveUser() throws Exception {
        User user = User.builder()
                .email("admin@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();
        userRepository.save(user);

        MvcResult result = mockMvc.perform(post("/auth/login")
                        .with(clientIp("10.0.0.10"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin@example.com",
                                  "password": "secret123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.refreshToken").isString())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(header().exists("X-Request-Id"))
                .andReturn();

        String responseBody = result.getResponse().getContentAsString();
        String refreshToken = objectMapper.readTree(responseBody).get("refreshToken").asText();
        String persistedTokenHash = refreshTokenRepository.findAll().get(0).getTokenHash();

        org.junit.jupiter.api.Assertions.assertNotEquals(refreshToken, persistedTokenHash);
        org.junit.jupiter.api.Assertions.assertEquals(
                1L,
                loginAuditEventRepository.countByEventType(LoginAuditEventType.LOGIN_SUCCESS)
        );
    }

    @Test
    void loginShouldRejectInactiveUser() throws Exception {
        User user = User.builder()
                .email("inactive@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.ROLE_ADMIN)
                .active(false)
                .build();
        userRepository.save(user);

        mockMvc.perform(post("/auth/login")
                        .with(clientIp("10.0.0.11"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "inactive@example.com",
                                  "password": "secret123"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("User account is inactive."));
    }

    @Test
    void repeatedLoginFailuresShouldCreateFailureAndBlockedAuditEvents() throws Exception {
        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(post("/auth/login")
                            .with(clientIp("10.0.0.12"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "email": "missing@example.com",
                                      "password": "wrong-secret"
                                    }
                                    """))
                    .andExpect(status().isUnauthorized());
        }

        org.junit.jupiter.api.Assertions.assertEquals(
                5L,
                loginAuditEventRepository.countByEventType(LoginAuditEventType.LOGIN_FAILURE)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                1L,
                loginAuditEventRepository.countByEventType(LoginAuditEventType.LOGIN_BLOCKED)
        );
    }

    @Test
    void reusedRefreshTokenShouldInvalidateSession() throws Exception {
        User user = User.builder()
                .email("admin@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();
        user = userRepository.save(user);

        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .with(clientIp("10.0.0.13"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin@example.com",
                                  "password": "secret123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isString())
                .andReturn();

        String refreshToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .get("refreshToken")
                .asText();

        mockMvc.perform(post("/auth/refresh")
                        .with(clientIp("10.0.0.13"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(refreshToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isString());

        mockMvc.perform(post("/auth/refresh")
                        .with(clientIp("10.0.0.13"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "refreshToken": "%s"
                                }
                                """.formatted(refreshToken)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Refresh token reuse detected. Please authenticate again."));
    }

    @Test
    void inactiveUserTokenShouldNotAccessProtectedEndpoint() throws Exception {
        User user = User.builder()
                .email("inactive-admin@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.ROLE_ADMIN)
                .active(false)
                .build();
        user = userRepository.save(user);

        String token = jwtService.generateAccessToken(user);

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required to access this resource."));
    }

    @Test
    void accessTokenIssuedBeforePasswordChangeShouldBeRejected() throws Exception {
        User user = User.builder()
                .email("admin@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();
        user = userRepository.save(user);

        String token = jwtService.generateAccessToken(user);

        user.setPassword(passwordEncoder.encode("new-secret123"));
        user.setPasswordChangedAt(java.time.Instant.now().plusSeconds(1));
        userRepository.save(user);

        mockMvc.perform(get("/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required to access this resource."));
    }

    @Test
    void healthEndpointsShouldBePublic() throws Exception {
        mockMvc.perform(get("/health/live"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/health/ready"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void deleteUserShouldAlsoRemovePersistedRefreshTokens() throws Exception {
        User admin = User.builder()
                .email("admin@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();
        admin = userRepository.save(admin);

        User managedUser = User.builder()
                .email("managed@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.ROLE_USER)
                .active(true)
                .build();
        managedUser = userRepository.save(managedUser);

        refreshTokenRepository.save(RefreshToken.builder()
                .tokenHash("hash-managed-user-token")
                .user(managedUser)
                .expiration(Instant.now().plusSeconds(3600))
                .revoked(false)
                .ipAddress("10.0.0.20")
                .userAgent("JUnit")
                .build());

        String adminToken = jwtService.generateAccessToken(admin);

        mockMvc.perform(delete("/users/{id}", managedUser.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        org.junit.jupiter.api.Assertions.assertTrue(userRepository.findById(managedUser.getId()).isEmpty());
        org.junit.jupiter.api.Assertions.assertTrue(refreshTokenRepository.findAll().isEmpty());
    }

    @Test
    void deleteShouldRejectRemovingLastAdministrator() throws Exception {
        User admin = User.builder()
                .email("only-admin@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();
        admin = userRepository.save(admin);

        String adminToken = jwtService.generateAccessToken(admin);

        mockMvc.perform(delete("/users/{id}", admin.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Cannot delete the last administrator"));
    }

    @Test
    void updateShouldRejectRemovingRoleFromLastAdministrator() throws Exception {
        User admin = User.builder()
                .email("only-admin@example.com")
                .password(passwordEncoder.encode("secret123"))
                .role(Role.ROLE_ADMIN)
                .active(true)
                .build();
        admin = userRepository.save(admin);

        String adminToken = jwtService.generateAccessToken(admin);

        mockMvc.perform(put("/users/{id}", admin.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "only-admin@example.com",
                                  "password": "secret123",
                                  "role": "ROLE_USER"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Cannot remove administrator role from the last administrator"));
    }
}
