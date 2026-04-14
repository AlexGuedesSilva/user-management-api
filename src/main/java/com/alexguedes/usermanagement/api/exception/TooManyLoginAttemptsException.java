package com.alexguedes.usermanagement.api.exception;

public class TooManyLoginAttemptsException extends RuntimeException {
	private static final long serialVersionUID = 1L;

	public TooManyLoginAttemptsException() {
        super("Too many login attempts. Try again later.");
    }
}
