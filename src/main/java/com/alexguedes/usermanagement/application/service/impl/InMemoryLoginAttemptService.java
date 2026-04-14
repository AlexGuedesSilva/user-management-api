package com.alexguedes.usermanagement.application.service.impl;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.alexguedes.usermanagement.application.port.out.LoginProtectionPort;
import com.alexguedes.usermanagement.infrastructure.config.properties.LoginProtectionProperties;
import com.alexguedes.usermanagement.infrastructure.logging.SecurityLogger;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.login-protection.redis-enabled", havingValue = "false")
public class InMemoryLoginAttemptService implements LoginProtectionPort {

    private final LoginProtectionProperties loginProtectionProperties;
    private final SecurityLogger securityLogger;
    private final Map<String, AttemptWindow> attemptsByIp = new ConcurrentHashMap<>();
    private final Map<String, Instant> blockedUntilByIp = new ConcurrentHashMap<>();

    @Override
    public void onLoginSucceeded(String ip) {
        blockedUntilByIp.remove(ip);
    }

    @Override
    public void onLoginFailed(String ip) {
        if (isBlocked(ip)) {
            return;
        }

        Instant now = Instant.now();
        AttemptWindow window = attemptsByIp.compute(ip, (key, current) -> {
            if (current == null || current.expiresAt().isBefore(now)) {
                return new AttemptWindow(1, now.plus(loginProtectionProperties.getAttemptWindow()));
            }
            return new AttemptWindow(current.attempts() + 1, current.expiresAt());
        });

        if (window.attempts() >= loginProtectionProperties.getMaxAttempts()) {
            blockedUntilByIp.put(ip, now.plus(loginProtectionProperties.getBlockDuration()));
            securityLogger.ipBlocked(ip, (long) window.attempts());
        }
    }

    @Override
    public boolean isBlocked(String ip) {
        Instant blockedUntil = blockedUntilByIp.get(ip);
        if (blockedUntil == null) {
            return false;
        }
        if (blockedUntil.isBefore(Instant.now())) {
            blockedUntilByIp.remove(ip);
            return false;
        }
        return true;
    }

    private record AttemptWindow(int attempts, Instant expiresAt) {
    }
}
