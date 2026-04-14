package com.alexguedes.usermanagement.application.port.in.auth;

import com.alexguedes.usermanagement.application.port.in.auth.command.LogoutCommand;

public interface LogoutUseCase {

    void logout(LogoutCommand command);
}
