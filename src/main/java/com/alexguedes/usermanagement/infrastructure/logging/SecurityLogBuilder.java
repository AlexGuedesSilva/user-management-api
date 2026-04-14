package com.alexguedes.usermanagement.infrastructure.logging;

import java.util.HashMap;
import java.util.Map;

public class SecurityLogBuilder {

    private final Map<String, Object> data = new HashMap<>();

    public static SecurityLogBuilder create() {
        return new SecurityLogBuilder();
    }

    public SecurityLogBuilder event(String event) {
        data.put("event", event);
        return this;
    }

    public SecurityLogBuilder ip(String ip) {
        data.put("ip", safe(ip));
        return this;
    }

    public SecurityLogBuilder email(String email) {
        data.put("email", safe(email));
        return this;
    }

    public SecurityLogBuilder path(String path) {
        data.put("path", safe(path));
        return this;
    }

    public SecurityLogBuilder method(String method) {
        data.put("method", safe(method));
        return this;
    }

    public SecurityLogBuilder userAgent(String userAgent) {
        data.put("userAgent", safe(userAgent));
        return this;
    }

    public SecurityLogBuilder attempts(Long attempts) {
        if (attempts != null) {
            data.put("attempts", attempts);
        }
        return this;
    }

    public Map<String, Object> build() {
        return data;
    }

    private String safe(String value) {
        return value != null ? value : "unknown";
    }
    
    public SecurityLogBuilder retryAfter(Long retryAfter) {
        this.data.put("retry_after", retryAfter);
        return this;
    }
}
