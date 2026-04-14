package com.alexguedes.usermanagement.api.exception;

public class RefreshTokenExpiredException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public RefreshTokenExpiredException() {
        super("Refresh token expired");
    }
}
