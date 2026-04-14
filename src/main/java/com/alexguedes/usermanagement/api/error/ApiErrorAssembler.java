package com.alexguedes.usermanagement.api.error;

import java.time.Instant;
import java.util.Map;

import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;

@Component
public class ApiErrorAssembler {

    public ApiErrorResponse build(HttpStatus status,
                                  String message,
                                  HttpServletRequest request) {
        return build(status, message, request, Map.of());
    }

    public ApiErrorResponse build(HttpStatus status,
                                  String message,
                                  HttpServletRequest request,
                                  Map<String, ?> details) {
        Map<String, ?> safeDetails = details == null ? Map.of() : details;

        return ApiErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .requestId(MDC.get("request_id"))
                .details(safeDetails.isEmpty() ? null : safeDetails)
                .build();
    }
}
