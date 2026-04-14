package com.alexguedes.usermanagement.application.port.out;

import java.util.Optional;

import com.alexguedes.usermanagement.domain.model.User;

public interface TokenProvider {

    String generateAccessToken(User user);

    Optional<AccessTokenClaims> parseAccessToken(String token);
}
