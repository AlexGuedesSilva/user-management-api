package com.alexguedes.usermanagement.api.exception;

public class InvalidCredentialsException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public InvalidCredentialsException() {
        super("Invalid email or password");
    }
}
