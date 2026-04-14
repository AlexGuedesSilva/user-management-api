package com.alexguedes.usermanagement.application.port.out;

import java.util.List;
import java.util.Optional;

import com.alexguedes.usermanagement.domain.enums.Role;
import com.alexguedes.usermanagement.domain.model.User;

public interface UserGateway {

    Optional<User> findByEmail(String email);

    Optional<User> findById(Long id);

    List<User> findAll();

    boolean existsByEmail(String email);

    boolean existsById(Long id);

    long count();

    long countByRole(Role role);

    User save(User user);

    void deleteById(Long id);
}
