package com.aiplatform.middleware.configuration.security;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Spring Security errors are raised in the filter chain, before any controller,
 * so {@code @RestControllerAdvice} never sees them. This handler forwards them
 * to Spring MVC's exception resolver, so the same {@code RestExceptionHandler}
 * builds the problem response for every API error.
 * <p>
 * Falls back to a bare status if no handler resolved the exception.
 */
public class SecurityProblemDetailHandler implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final HandlerExceptionResolver resolver;

    public SecurityProblemDetailHandler(HandlerExceptionResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public void commence(
        HttpServletRequest request,
        HttpServletResponse response,
        AuthenticationException exception
    ) throws IOException {
        resolve(request, response, exception, HttpStatus.UNAUTHORIZED);
    }

    @Override
    public void handle(
        HttpServletRequest request,
        HttpServletResponse response,
        AccessDeniedException exception
    ) throws IOException {
        resolve(request, response, exception, HttpStatus.FORBIDDEN);
    }

    private void resolve(
        HttpServletRequest request,
        HttpServletResponse response,
        Exception exception,
        HttpStatus fallbackStatus
    ) throws IOException {
        if (resolver.resolveException(request, response, null, exception) == null) {
            response.sendError(fallbackStatus.value());
        }
    }
}
