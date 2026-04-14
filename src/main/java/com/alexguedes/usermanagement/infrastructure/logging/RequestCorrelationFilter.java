package com.alexguedes.usermanagement.infrastructure.logging;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.alexguedes.usermanagement.infrastructure.security.context.ClientContext;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class RequestCorrelationFilter extends OncePerRequestFilter {

    private static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final String CLIENT_CONTEXT = "CLIENT_CONTEXT";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String requestId = Optional.ofNullable(request.getHeader(REQUEST_ID_HEADER))
                .filter(header -> !header.isBlank())
                .orElseGet(() -> UUID.randomUUID().toString());

        long startTime = System.currentTimeMillis();

        // Mirror the request correlation id back to the client.
        response.setHeader(REQUEST_ID_HEADER, requestId);

        // Reuse the client context resolved by the previous filter.
        ClientContext context = (ClientContext) request.getAttribute(CLIENT_CONTEXT);
        String ip = context != null ? context.getIp() : "unknown";
        String userAgent = context != null ? context.getUserAgent() : "unknown";
        String fingerprint = context != null ? context.getFingerprint() : "unknown";

        try {
            // Populate MDC before the request is processed.
            MDC.put("request_id", requestId);
            MDC.put("http_method", request.getMethod());
            MDC.put("http_path", request.getRequestURI());
            MDC.put("client_ip", ip);
            MDC.put("user_agent", userAgent);
            MDC.put("fingerprint", fingerprint);

            filterChain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - startTime;

            // Emit a single structured log per request.
            log.atInfo()
                    .addKeyValue("event", "HTTP_REQUEST_COMPLETED")
                    .addKeyValue("request_id", requestId)
                    .addKeyValue("method", request.getMethod())
                    .addKeyValue("path", request.getRequestURI())
                    .addKeyValue("status", response.getStatus())
                    .addKeyValue("duration_ms", duration)
                    .addKeyValue("client_ip", ip)
                    .addKeyValue("user_agent", userAgent)
                    .addKeyValue("fingerprint", fingerprint)
                    .log("http_request");

            // Clear MDC to avoid leaking values across threads.
            MDC.clear();
        }
    }
}
