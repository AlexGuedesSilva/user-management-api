package com.alexguedes.usermanagement.api.dto.request;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

class AuthRequestDTOTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldDeserializeJsonPayload() throws Exception {
        String json = """
                {
                  "email": "user@example.com",
                  "password": "secret123"
                }
                """;

        AuthRequestDTO dto = objectMapper.readValue(json, AuthRequestDTO.class);

        assertEquals("user@example.com", dto.getEmail());
        assertEquals("secret123", dto.getPassword());
    }
}
