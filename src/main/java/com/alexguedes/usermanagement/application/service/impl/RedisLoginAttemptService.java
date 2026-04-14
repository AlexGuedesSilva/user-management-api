package com.alexguedes.usermanagement.application.service.impl;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import com.alexguedes.usermanagement.application.port.out.LoginProtectionPort;
import com.alexguedes.usermanagement.infrastructure.config.properties.LoginProtectionProperties;
import com.alexguedes.usermanagement.infrastructure.logging.SecurityLogger;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.login-protection.redis-enabled", havingValue = "true", matchIfMissing = true)
public class RedisLoginAttemptService implements LoginProtectionPort {

    private final LoginProtectionProperties loginProtectionProperties;
    private final SecurityLogger securityLogger;
    private final StringRedisTemplate redisTemplate;

    private String attemptsKey(String ip) {
        return "login:attempts:" + ip;
    }

    private String blockedKey(String ip) {
        return "login:blocked:" + ip;
    }

    @Override
    public void onLoginSucceeded(String ip) {
        // Keep the attempt counter window to avoid trivial bypasses.
        redisTemplate.delete(blockedKey(ip));
    }

    @Override
    public void onLoginFailed(String ip) {

        // Ignore new failures while the client is already blocked.
        if (isBlocked(ip)) {
            return;
        }

        String attemptsKey = attemptsKey(ip);
        String blockedKey = blockedKey(ip);

        Long attempts = redisTemplate.opsForValue().increment(attemptsKey);

        if (attempts != null && attempts == 1) {
            redisTemplate.expire(attemptsKey, loginProtectionProperties.getAttemptWindow());
        }

        if (attempts != null && attempts >= loginProtectionProperties.getMaxAttempts()) {
            redisTemplate.opsForValue().set(
                    blockedKey,
                    "BLOCKED",
                    loginProtectionProperties.getBlockDuration()
            );

            securityLogger.ipBlocked(ip, attempts);
            return;
        }
    }

    @Override
    public boolean isBlocked(String ip) {
        return redisTemplate.opsForValue().get(blockedKey(ip)) != null;
    }
}
