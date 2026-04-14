package com.alexguedes.usermanagement.infrastructure.security.context;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ClientContext {

    private final String ip;
    private final String userAgent;
    private final String fingerprint;

}
