package com.alexguedes.usermanagement.application.usecase.auth;

import com.alexguedes.usermanagement.domain.model.RefreshToken;

public record IssuedRefreshToken(
        String rawToken,
        RefreshToken persistedToken
) {
}
