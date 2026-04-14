package com.alexguedes.usermanagement.infrastructure.persistence.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.alexguedes.usermanagement.domain.enums.LoginAuditEventType;
import com.alexguedes.usermanagement.domain.model.LoginAuditEvent;

public interface LoginAuditEventRepository extends JpaRepository<LoginAuditEvent, Long> {

    long countByEventType(LoginAuditEventType eventType);

    List<LoginAuditEvent> findAllByOrderByCreatedAtAsc();
}
