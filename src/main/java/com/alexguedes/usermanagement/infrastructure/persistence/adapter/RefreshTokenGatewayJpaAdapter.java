package com.alexguedes.usermanagement.infrastructure.persistence.adapter;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.alexguedes.usermanagement.application.port.out.RefreshTokenGateway;
import com.alexguedes.usermanagement.application.usecase.auth.RefreshTokenHasher;
import com.alexguedes.usermanagement.domain.model.RefreshToken;
import com.alexguedes.usermanagement.infrastructure.persistence.repository.RefreshTokenRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class RefreshTokenGatewayJpaAdapter implements RefreshTokenGateway {

    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenHasher refreshTokenHasher;

    @Override
    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByTokenHash(refreshTokenHasher.hash(token));
    }

    @Override
    public List<RefreshToken> findActiveTokensByUserId(Long userId) {
        return refreshTokenRepository.findAllByUserIdAndRevokedFalse(userId);
    }

    @Override
    public void deleteAllByUserId(Long userId) {
        refreshTokenRepository.deleteAllByUserId(userId);
    }

    @Override
    public RefreshToken save(RefreshToken refreshToken) {
        return refreshTokenRepository.save(refreshToken);
    }

    @Override
    public void saveAll(List<RefreshToken> refreshTokens) {
        refreshTokenRepository.saveAll(refreshTokens);
    }
}
