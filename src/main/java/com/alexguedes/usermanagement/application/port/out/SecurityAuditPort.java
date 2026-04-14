package com.alexguedes.usermanagement.application.port.out;

public interface SecurityAuditPort {

    void loginFailed(String ip, String userAgent, String email);

    void loginSuccess(String ip, String userAgent, String email);

    void loginBlocked(String ip, String userAgent, String email);

    void loginBlockedAttempt(String ip, String userAgent, String email);

    void inactiveUserAttempt(String ip, String userAgent, String email);

    void refreshTokenReuseDetected(String ip, String userAgent, String token);
}
