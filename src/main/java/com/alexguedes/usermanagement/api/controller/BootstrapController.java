package com.alexguedes.usermanagement.api.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.alexguedes.usermanagement.api.dto.request.BootstrapAdminRequestDTO;
import com.alexguedes.usermanagement.api.dto.response.UserResponseDTO;
import com.alexguedes.usermanagement.application.port.in.user.BootstrapAdminUseCase;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/bootstrap")
@RequiredArgsConstructor
public class BootstrapController {

    private final BootstrapAdminUseCase bootstrapAdminUseCase;

    @PostMapping("/admin")
    public ResponseEntity<UserResponseDTO> bootstrapAdmin(
            @Valid @RequestBody BootstrapAdminRequestDTO request) {
        return ResponseEntity.ok(bootstrapAdminUseCase.bootstrapAdmin(request));
    }
}
