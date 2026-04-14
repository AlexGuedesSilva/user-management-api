package com.alexguedes.usermanagement.application.service;

public interface LoginAttemptService {

	void loginSucceeded(String ip);

    void loginFailed(String ip);

    boolean isBlocked(String ip);
}
