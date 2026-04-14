package com.alexguedes.usermanagement.infrastructure.logging;

import org.springframework.stereotype.Component;

import com.alexguedes.usermanagement.application.port.out.SecurityAuditPort;
import com.alexguedes.usermanagement.domain.enums.LoginAuditEventType;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class SecurityAuditLoggerAdapter implements SecurityAuditPort {

    private final SecurityLogger securityLogger;
    private final LoginAuditTrailRecorder loginAuditTrailRecorder;

    @Override
    public void loginFailed(String ip, String userAgent, String email) {
        securityLogger.loginFailed(ip, userAgent, email);
        loginAuditTrailRecorder.record(LoginAuditEventType.LOGIN_FAILURE, ip, userAgent, email);
    }

    @Override
    public void loginSuccess(String ip, String userAgent, String email) {
        securityLogger.loginSuccess(ip, userAgent, email);
        loginAuditTrailRecorder.record(LoginAuditEventType.LOGIN_SUCCESS, ip, userAgent, email);
    }

    @Override
    public void loginBlocked(String ip, String userAgent, String email) {
        securityLogger.loginBlocked(ip, userAgent, email);
        loginAuditTrailRecorder.record(LoginAuditEventType.LOGIN_BLOCKED, ip, userAgent, email);
    }

    @Override
    public void loginBlockedAttempt(String ip, String userAgent, String email) {
        securityLogger.loginBlockedAttempt(ip, userAgent, email);
        loginAuditTrailRecorder.record(LoginAuditEventType.LOGIN_BLOCKED, ip, userAgent, email);
    }

    @Override
    public void inactiveUserAttempt(String ip, String userAgent, String email) {
        securityLogger.inactiveUserAttempt(ip, userAgent, email);
    }

    @Override
    public void refreshTokenReuseDetected(String ip, String userAgent, String token) {
        securityLogger.refreshTokenReuseDetected(ip, userAgent, token);
    }
}
