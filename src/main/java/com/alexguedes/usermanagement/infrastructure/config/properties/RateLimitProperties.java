package com.alexguedes.usermanagement.infrastructure.config.properties;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.rate-limit")
public class RateLimitProperties {

    private boolean redisEnabled = true;
    private Login login = new Login();

    @Getter
    @Setter
    public static class Login {
        private int capacity = 5;
        private int refillTokens = 5;
        private Duration refillDuration = Duration.ofMinutes(1);
    }
}
