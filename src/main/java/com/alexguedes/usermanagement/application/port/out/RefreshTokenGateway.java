package com.alexguedes.usermanagement.application.port.out;

import java.util.List;
import java.util.Optional;

import com.alexguedes.usermanagement.domain.model.RefreshToken;

public interface RefreshTokenGateway {

    Optional<RefreshToken> findByToken(String token);

    List<RefreshToken> findActiveTokensByUserId(Long userId);

    void deleteAllByUserId(Long userId);

    RefreshToken save(RefreshToken refreshToken);

    void saveAll(List<RefreshToken> refreshTokens);
}
