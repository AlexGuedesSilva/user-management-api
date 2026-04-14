package com.alexguedes.usermanagement.api.dto.response;

import lombok.Data;

@Data
public class UserResponseDTO {
    private Long id;
    private String email;
    private String role;
    private boolean active;
}
