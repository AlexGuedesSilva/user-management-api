package com.alexguedes.usermanagement.infrastructure.security.filter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.alexguedes.usermanagement.infrastructure.security.context.ClientContext;
import com.alexguedes.usermanagement.infrastructure.security.util.ClientIpService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ClientContextFilter extends OncePerRequestFilter {

    private static final String ATTRIBUTE_NAME = "CLIENT_CONTEXT";

    private final ClientIpService clientIpService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String ip = clientIpService.getClientIp(request);
        String userAgent = request.getHeader("User-Agent");

        String fingerprint = generateFingerprint(ip, userAgent);

        ClientContext context = ClientContext.builder()
                .ip(ip)
                .userAgent(userAgent)
                .fingerprint(fingerprint)
                .build();

        request.setAttribute(ATTRIBUTE_NAME, context);

        filterChain.doFilter(request, response);
    }

    private String generateFingerprint(String ip, String userAgent) {
        try {
            String raw = ip + "|" + userAgent;

            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw.getBytes(StandardCharsets.UTF_8));

            return Base64.getEncoder().encodeToString(hash);

        } catch (Exception e) {
            return "unknown";
        }
    }
}
