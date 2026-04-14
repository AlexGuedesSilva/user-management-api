package com.alexguedes.usermanagement.infrastructure.logging;

import java.util.Map;

import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class SecurityLogger {

    private void writeInfo(Map<String, Object> data) {
        writeLog(log.atInfo(), data);
    }

    private void writeWarn(Map<String, Object> data) {
        writeLog(log.atWarn(), data);
    }

    private void writeLog(LoggingEventBuilder builder, Map<String, Object> data) {
        data.forEach(builder::addKeyValue);
        builder.log("security_event");
    }

    // Authentication failed due to invalid credentials.
    public void loginFailed(String ip, String userAgent, String email) {
        writeWarn(
            SecurityLogBuilder.create()
                .event("AUTH_LOGIN_FAILED")
                .ip(ip)
                .userAgent(userAgent)
                .email(email)
                .build()
        );
    }

    // Authentication succeeded.
    public void loginSuccess(String ip, String userAgent, String email) {
        writeInfo(
            SecurityLogBuilder.create()
                .event("AUTH_LOGIN_SUCCESS")
                .ip(ip)
                .userAgent(userAgent)
                .email(email)
                .build()
        );
    }

    // Authentication caused the user/IP combination to enter blocked state.
    public void loginBlocked(String ip, String userAgent, String email) {
        writeWarn(
            SecurityLogBuilder.create()
                .event("AUTH_LOGIN_BLOCKED")
                .ip(ip)
                .userAgent(userAgent)
                .email(email)
                .build()
        );
    }

    // The client IP was blocked after too many failed attempts.
    public void ipBlocked(String ip, Long attempts) {
        writeWarn(
            SecurityLogBuilder.create()
                .event("SECURITY_IP_BLOCKED")
                .ip(ip)
                .attempts(attempts)
                .build()
        );
    }

    // A request was rejected because the client IP is currently blocked.
    public void blockedRequest(String ip, String path, String method, String userAgent) {
        writeWarn(
            SecurityLogBuilder.create()
                .event("SECURITY_BLOCKED_REQUEST")
                .ip(ip)
                .path(path)
                .method(method)
                .userAgent(userAgent)
                .build()
        );
    }

    // A login attempt was made from an IP that is already blocked.
    public void loginBlockedAttempt(String ip, String userAgent, String email) {
        writeWarn(
            SecurityLogBuilder.create()
                .event("AUTH_LOGIN_BLOCKED_ATTEMPT")
                .ip(ip)
                .userAgent(userAgent)
                .email(email)
                .build()
        );
    }

    public void ipBlockedRequest(String ip, String path, String method, String userAgent) {
        writeWarn(
            SecurityLogBuilder.create()
                .event("SECURITY_IP_BLOCKED_REQUEST")
                .ip(ip)
                .path(path)
                .method(method)
                .userAgent(userAgent)
                .build()
        );
    }

    public void rateLimitExceeded(String ip, long waitSeconds, String path, String method, String userAgent) {
        writeWarn(
            SecurityLogBuilder.create()
                .event("RATE_LIMIT_EXCEEDED")
                .ip(ip)
                .path(path)
                .method(method)
                .userAgent(userAgent)
                .retryAfter(waitSeconds)
                .build()
        );
    }

    public void inactiveUserAttempt(String ip, String userAgent, String email) {
        writeWarn(
            SecurityLogBuilder.create()
                .event("AUTH_INACTIVE_USER_ATTEMPT")
                .ip(ip)
                .userAgent(userAgent)
                .email(email)
                .build()
        );
    }

    public void refreshTokenReuseDetected(String ip, String userAgent, String token) {
        writeWarn(
            SecurityLogBuilder.create()
                .event("AUTH_REFRESH_TOKEN_REUSE_DETECTED")
                .ip(ip)
                .userAgent(userAgent)
                .build()
        );
    }
}
