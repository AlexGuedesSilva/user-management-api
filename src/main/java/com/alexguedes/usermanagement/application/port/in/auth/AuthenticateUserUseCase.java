package com.alexguedes.usermanagement.application.port.in.auth;

import com.alexguedes.usermanagement.application.port.in.auth.command.AuthenticateUserCommand;
import com.alexguedes.usermanagement.application.port.in.auth.result.SessionTokens;

public interface AuthenticateUserUseCase {

    SessionTokens authenticate(AuthenticateUserCommand command);
}
