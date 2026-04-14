package com.alexguedes.usermanagement.infrastructure.security.ratelimit.filter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.alexguedes.usermanagement.infrastructure.logging.SecurityLogger;
import com.alexguedes.usermanagement.infrastructure.security.ratelimit.key.LoginRateLimitKeyGenerator;
import com.alexguedes.usermanagement.infrastructure.security.ratelimit.log.RateLimitLogThrottler;
import com.alexguedes.usermanagement.infrastructure.security.ratelimit.model.RateLimitType;
import com.alexguedes.usermanagement.infrastructure.security.ratelimit.service.RateLimitService;
import com.alexguedes.usermanagement.infrastructure.web.error.ApiErrorResponseWriter;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class SecurityRateLimitFilter extends OncePerRequestFilter {

    private static final String LOGIN_PATH = "/auth/login";

    private final RateLimitService rateLimitService;
    private final SecurityLogger securityLogger;
    private final RateLimitLogThrottler rateLimitLogThrottler;
    private final LoginRateLimitKeyGenerator keyGenerator;
    private final ApiErrorResponseWriter apiErrorResponseWriter;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !LOGIN_PATH.equals(request.getRequestURI())
                || !"POST".equalsIgnoreCase(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        List<String> keys = keyGenerator.generateKeys(request);
        Map<String, Bucket> buckets = rateLimitService.resolveBuckets(keys, RateLimitType.LOGIN);

        for (Map.Entry<String, Bucket> entry : buckets.entrySet()) {
            String key = entry.getKey();
            Bucket bucket = entry.getValue();

            ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

            if (!probe.isConsumed()) {
                long waitSeconds = probe.getNanosToWaitForRefill() / 1_000_000_000;

                if (rateLimitLogThrottler.shouldLog(key)) {
                    securityLogger.rateLimitExceeded(
                            key,
                            waitSeconds,
                            request.getRequestURI(),
                            request.getMethod(),
                            request.getHeader("User-Agent")
                    );
                }

                response.setHeader("Retry-After", String.valueOf(waitSeconds));
                apiErrorResponseWriter.write(
                        request,
                        response,
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Too many requests. Try again in " + waitSeconds + " seconds.",
                        Map.of("retryAfterSeconds", waitSeconds)
                );
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}