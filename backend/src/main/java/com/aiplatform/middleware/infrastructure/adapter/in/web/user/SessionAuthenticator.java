package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import java.util.Objects;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;

/**
 * Stores an authentication in the HTTP session, under a new session id
 * (protection against session fixation).
 */
public class SessionAuthenticator {

    private final UserDetailsService userDetailsService;
    private final SecurityContextRepository securityContextRepository;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;

    public SessionAuthenticator(
        UserDetailsService userDetailsService,
        SecurityContextRepository securityContextRepository,
        SessionAuthenticationStrategy sessionAuthenticationStrategy
    ) {
        this.userDetailsService = Objects.requireNonNull(userDetailsService);
        this.securityContextRepository = Objects.requireNonNull(securityContextRepository);
        this.sessionAuthenticationStrategy = Objects.requireNonNull(sessionAuthenticationStrategy);
    }

    /** Opens (or renews) the session for an authentication just checked by the AuthenticationManager. */
    public void establish(
        Authentication authenticated,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        request.getSession(true);

        sessionAuthenticationStrategy.onAuthentication(authenticated, request, response);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authenticated);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
    }

    /**
     * Reloads the principal of the current user and renews the session.
     * Used after a password change: the current session takes the new
     * credentials and stays valid, the other ones are closed by
     * {@code SessionRevalidationFilter}.
     */
    public void refresh(
        String username,
        HttpServletRequest request,
        HttpServletResponse response
    ) {
        UserDetails principal = userDetailsService.loadUserByUsername(username);
        if (principal instanceof CredentialsContainer credentials) {
            credentials.eraseCredentials();
        }

        establish(
            UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()),
            request,
            response
        );
    }
}
