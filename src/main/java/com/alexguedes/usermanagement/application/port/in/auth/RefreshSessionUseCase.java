package com.alexguedes.usermanagement.application.port.in.auth;

import com.alexguedes.usermanagement.application.port.in.auth.command.RefreshSessionCommand;
import com.alexguedes.usermanagement.application.port.in.auth.result.SessionTokens;

public interface RefreshSessionUseCase {

    SessionTokens refresh(RefreshSessionCommand command);
}
