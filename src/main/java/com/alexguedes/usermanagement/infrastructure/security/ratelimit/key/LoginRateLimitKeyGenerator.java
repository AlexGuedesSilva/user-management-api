package com.alexguedes.usermanagement.infrastructure.security.ratelimit.key;

import java.util.List;

import org.springframework.stereotype.Component;

import com.alexguedes.usermanagement.infrastructure.security.ratelimit.util.JsonBodyExtractor;
import com.alexguedes.usermanagement.infrastructure.security.util.ClientIpService;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class LoginRateLimitKeyGenerator implements RateLimitKeyGenerator {

    private final ClientIpService clientIpService;
    private final JsonBodyExtractor jsonBodyExtractor;

    @Override
    public List<String> generateKeys(HttpServletRequest request) {

        String ip = clientIpService.getClientIp(request);
        String email = jsonBodyExtractor.extractEmail(request);

        return List.of(
                "LOGIN:IP:" + ip,
                "LOGIN:EMAIL:" + email,
                "LOGIN:IP_EMAIL:" + ip + ":" + email
        );
    }
}
