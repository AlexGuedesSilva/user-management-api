package com.alexguedes.usermanagement.infrastructure.security.ratelimit.util;

import com.alexguedes.usermanagement.infrastructure.web.wrapper.CachedBodyHttpServletRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Component;

@Component
public class JsonBodyExtractor {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public String extractEmail(HttpServletRequest request) {
        try {
            if (request instanceof CachedBodyHttpServletRequest cachedRequest) {

                String body = cachedRequest.getCachedBodyAsString();

                if (body == null || body.isBlank()) {
                    return "unknown";
                }

                JsonNode jsonNode = objectMapper.readTree(body);

                JsonNode emailNode = jsonNode.get("email");

                if (emailNode == null || emailNode.asText().isBlank()) {
                    return "unknown";
                }

                return emailNode.asText().toLowerCase().trim();
            }

        } catch (Exception e) {
            return "unknown";
        }

        return "unknown";
    }
}
