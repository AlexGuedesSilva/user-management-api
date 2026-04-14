package com.alexguedes.usermanagement.application.port.out;

public interface LoginProtectionPort {

    void onLoginSucceeded(String ip);

    void onLoginFailed(String ip);

    boolean isBlocked(String ip);
}
