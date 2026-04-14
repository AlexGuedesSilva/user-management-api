package com.alexguedes.usermanagement.infrastructure.security.filter;

import lombok.RequiredArgsConstructor;

import java.io.IOException;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import com.alexguedes.usermanagement.application.port.out.AccessTokenClaims;
import com.alexguedes.usermanagement.application.port.out.TokenProvider;
import com.alexguedes.usermanagement.application.port.out.UserGateway;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * JWT authentication filter.
 *
 * <p>This filter intercepts every HTTP request and checks if it contains
 * a valid JWT token in the Authorization header.</p>
 *
 * <p>If a valid token is found:</p>
 * <ul>
 *     <li>The email is extracted from the token</li>
 *     <li>The user is loaded from the database</li>
 *     <li>An authentication object is created</li>
 *     <li>The authentication is stored in the SecurityContext</li>
 * </ul>
 *
 * <p>This allows Spring Security to treat the request as authenticated
 * for the remainder of the filter chain.</p>
 *
 * <p>The filter runs once per request by extending {@link OncePerRequestFilter}.</p>
 */
@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    /**
     * Service responsible for JWT token operations
     * such as validation and claim extraction.
     */
    private final TokenProvider tokenProvider;

    /**
     * Repository used to retrieve user information
     * from the database.
     */
    private final UserGateway userGateway;

    /**
     * Core filtering logic executed for every incoming HTTP request.
     *
     * <p>This method:</p>
     * <ol>
     *     <li>Extracts the Authorization header</li>
     *     <li>Validates the JWT token</li>
     *     <li>Retrieves the user from the database</li>
     *     <li>Creates an authentication token</li>
     *     <li>Stores it in the Spring Security context</li>
     * </ol>
     *
     * @param request HTTP request
     * @param response HTTP response
     * @param filterChain Spring filter chain
     * @throws IOException if an input/output error occurs
     * @throws ServletException if the request cannot be processed
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws IOException, ServletException {

        final String authHeader = request.getHeader("Authorization");
        AccessTokenClaims claims = null;

        // Extract token from Authorization header
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            claims = tokenProvider.parseAccessToken(authHeader.substring(7)).orElse(null);
        }

        // Authenticate user if token is valid and not already authenticated
        if (claims != null && SecurityContextHolder.getContext().getAuthentication() == null) {

            var user = userGateway.findByEmail(claims.email()).orElse(null);

            if (user != null
                    && user.isActive()
                    && isTokenIssuedAfterLatestPasswordChange(user.getPasswordChangedAt(), claims.issuedAt())) {
                var authToken = new UsernamePasswordAuthenticationToken(
                        user,
                        null,
                        java.util.List.of(() -> user.getRole().name())
                );

                authToken.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request)
                );

                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isTokenIssuedAfterLatestPasswordChange(java.time.Instant passwordChangedAt,
                                                           java.time.Instant tokenIssuedAt) {
        if (passwordChangedAt == null) {
            return true;
        }

        return !tokenIssuedAt.isBefore(passwordChangedAt);
    }
}
