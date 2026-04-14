package com.alexguedes.usermanagement.infrastructure.logging;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.alexguedes.usermanagement.domain.enums.LoginAuditEventType;
import com.alexguedes.usermanagement.domain.model.LoginAuditEvent;
import com.alexguedes.usermanagement.infrastructure.persistence.repository.LoginAuditEventRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class LoginAuditTrailRecorder {

    private final LoginAuditEventRepository loginAuditEventRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(LoginAuditEventType eventType, String ip, String userAgent, String email) {
        loginAuditEventRepository.save(LoginAuditEvent.builder()
                .eventType(eventType)
                .ipAddress(safe(ip))
                .userAgent(safe(userAgent))
                .email(safe(email))
                .requestId(safe(MDC.get("request_id")))
                .build());
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }
}
