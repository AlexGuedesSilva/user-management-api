package com.alexguedes.usermanagement.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AuthRequestDTO {
	
	@Email
	@NotBlank
    private String email;
    
	@NotBlank
	@Size(min = 6)
	private String password;
}
