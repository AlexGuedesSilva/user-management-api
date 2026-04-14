package com.alexguedes.usermanagement.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserRequestDTO {
	
	@Email
	@NotBlank
    private String email;

	@Size(min = 6, message = "password must be at least 6 characters")
    private String password;
	
	@NotBlank
	@Pattern(regexp = "ROLE_USER|ROLE_ADMIN", message = "role must be ROLE_USER or ROLE_ADMIN")
    private String role; // "ROLE_USER" ou "ROLE_ADMIN"

}
