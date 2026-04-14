package com.alexguedes.usermanagement.infrastructure.security.ratelimit.key;

import java.util.List;

import jakarta.servlet.http.HttpServletRequest;

public interface RateLimitKeyGenerator {
    List<String> generateKeys(HttpServletRequest request);
}
