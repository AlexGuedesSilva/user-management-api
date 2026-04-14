package com.alexguedes.usermanagement.infrastructure.security.filter;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.alexguedes.usermanagement.application.port.out.LoginProtectionPort;
import com.alexguedes.usermanagement.infrastructure.logging.SecurityLogger;
import com.alexguedes.usermanagement.infrastructure.security.util.ClientIpService;
import com.alexguedes.usermanagement.infrastructure.web.error.ApiErrorResponseWriter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class IpBlockingFilter extends OncePerRequestFilter {

    private final LoginProtectionPort loginProtectionPort;
    private final ClientIpService clientIpService;
    private final SecurityLogger securityLogger;
    private final ApiErrorResponseWriter apiErrorResponseWriter;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !(path.startsWith("/auth/login") || path.startsWith("/auth/refresh"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String ip = clientIpService.getClientIp(request);

        if (loginProtectionPort.isBlocked(ip)) {
            securityLogger.blockedRequest(
                    ip,
                    request.getRequestURI(),
                    request.getMethod(),
                    request.getHeader("User-Agent")
            );

            apiErrorResponseWriter.write(
                    request,
                    response,
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Your IP is temporarily blocked. Try again later."
            );
            return;
        }

        filterChain.doFilter(request, response);
    }
}
