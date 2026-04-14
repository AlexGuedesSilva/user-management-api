package com.alexguedes.usermanagement.infrastructure.security.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.util.Set;
import java.util.stream.Collectors;

import com.alexguedes.usermanagement.infrastructure.config.properties.SecurityProperties;

@Component
public class ClientIpService {

    private final boolean trustForwardHeaders;
    private final Set<String> trustedProxyIps;

    public ClientIpService(SecurityProperties securityProperties) {
        this.trustForwardHeaders = securityProperties.isTrustForwardHeaders();
        this.trustedProxyIps = securityProperties.getTrustedProxies().stream()
                .map(String::trim)
                .filter(proxy -> !proxy.isBlank())
                .map(this::normalizeIp)
                .collect(Collectors.toSet());
    }

    public String getClientIp(HttpServletRequest request) {
        String ip = extractIp(request);
        return normalizeIp(ip);
    }

    private String extractIp(HttpServletRequest request) {
        String remoteIp = normalizeIp(request.getRemoteAddr());

        if (!trustForwardHeaders || !trustedProxyIps.contains(remoteIp)) {
            return remoteIp;
        }

        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }

        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }

        return remoteIp;
    }

    private String normalizeIp(String ip) {
        try {
            InetAddress address = InetAddress.getByName(ip);

            if (address.isLoopbackAddress()) {
                return "127.0.0.1";
            }

            return address.getHostAddress();
        } catch (Exception e) {
            return ip;
        }
    }

    public String getUserAgent(HttpServletRequest request) {
        return request.getHeader("User-Agent");
    }
}
