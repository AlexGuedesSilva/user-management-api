package com.alexguedes.usermanagement.infrastructure.security.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import com.alexguedes.usermanagement.infrastructure.config.properties.SecurityProperties;

class ClientIpServiceTest {

    @Test
    void shouldIgnoreForwardedHeadersByDefault() {
        SecurityProperties properties = new SecurityProperties();
        properties.getTrustedProxies().add("127.0.0.1");
        ClientIpService clientIpService = new ClientIpService(properties);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.10");
        request.addHeader("X-Forwarded-For", "203.0.113.5");

        assertEquals("198.51.100.10", clientIpService.getClientIp(request));
    }

    @Test
    void shouldUseForwardedHeadersOnlyFromTrustedProxy() {
        SecurityProperties properties = new SecurityProperties();
        properties.setTrustForwardHeaders(true);
        properties.getTrustedProxies().add("127.0.0.1");
        ClientIpService clientIpService = new ClientIpService(properties);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("X-Forwarded-For", "203.0.113.5, 127.0.0.1");

        assertEquals("203.0.113.5", clientIpService.getClientIp(request));
    }
}
