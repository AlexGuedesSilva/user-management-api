package com.alexguedes.usermanagement.infrastructure.security.ratelimit.log;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

@Component
public class RateLimitLogThrottler {

    private static final long LOG_INTERVAL_SECONDS = 10;

    private final ConcurrentHashMap<String, Instant> lastLogMap = new ConcurrentHashMap<>();

    public boolean shouldLog(String key) {
        Instant now = Instant.now();

        return lastLogMap.compute(key, (currentKey, lastLog) -> {
            if (lastLog == null || lastLog.plusSeconds(LOG_INTERVAL_SECONDS).isBefore(now)) {
                return now;
            }
            return lastLog;
        }) == now;
    }
}
