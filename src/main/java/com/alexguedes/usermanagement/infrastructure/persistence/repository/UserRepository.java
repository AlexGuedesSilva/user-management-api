package com.alexguedes.usermanagement.infrastructure.persistence.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.alexguedes.usermanagement.domain.enums.Role;
import com.alexguedes.usermanagement.domain.model.User;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    long count();
    long countByRole(Role role);
}
