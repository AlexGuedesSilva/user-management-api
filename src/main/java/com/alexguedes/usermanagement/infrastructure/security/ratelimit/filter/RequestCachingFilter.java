package com.alexguedes.usermanagement.infrastructure.security.ratelimit.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.alexguedes.usermanagement.infrastructure.web.wrapper.CachedBodyHttpServletRequest;

import java.io.IOException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestCachingFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request,
                         ServletResponse response,
                         FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;

        CachedBodyHttpServletRequest wrappedRequest =
                new CachedBodyHttpServletRequest(httpRequest);

        chain.doFilter(wrappedRequest, response);
    }
}
