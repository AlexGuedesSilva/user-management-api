package com.alexguedes.usermanagement.infrastructure.config.properties;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.login-protection")
public class LoginProtectionProperties {

    private boolean redisEnabled = true;
    private int maxAttempts = 5;
    private Duration attemptWindow = Duration.ofMinutes(1);
    private Duration blockDuration = Duration.ofMinutes(5);
}
