package com.aiplatform.middleware.infrastructure.adapter.in.web.security;

import java.io.IOException;
import java.util.Objects;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.filter.OncePerRequestFilter;

import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * Re-checks on each request that the session still matches the account.
 * <p>
 * Sessions live in memory and are not indexed by user, so they cannot be
 * closed from elsewhere. Instead, a session stays valid only while the
 * account, reloaded from the database, still matches the principal stored at
 * login:
 * <ul>
 *   <li>same email (an email change closes every session),</li>
 *   <li>same user id,</li>
 *   <li>account active (a deactivated or suspended user loses access at once),</li>
 *   <li>same platform administrator flag: the authorities are frozen in the
 *       session at login, so a granted or revoked role closes the session
 *       (a former admin loses the URL guard too, a new one logs in again),</li>
 *   <li>same password, compared through a fingerprint of the hash
 *       (a password change or reset closes the other sessions).</li>
 * </ul>
 * A stale session is invalidated and the request continues anonymously:
 * protected endpoints answer {@code 401}, public ones (login...) still work.
 */
public class SessionRevalidationFilter extends OncePerRequestFilter {

    private final UserDetailsService userDetailsService;
    private final SecurityContextHolderStrategy contextHolderStrategy =
        SecurityContextHolder.getContextHolderStrategy();

    public SessionRevalidationFilter(UserDetailsService userDetailsService) {
        this.userDetailsService = Objects.requireNonNull(userDetailsService);
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication authentication = contextHolderStrategy.getContext().getAuthentication();

        if (authentication != null
                && authentication.getPrincipal() instanceof AuthenticatedUser principal
                && !isStillValid(principal)) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            contextHolderStrategy.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    private boolean isStillValid(AuthenticatedUser principal) {
        UserDetails current;
        try {
            current = userDetailsService.loadUserByUsername(principal.getUsername());
        } catch (UsernameNotFoundException exception) {
            return false;
        }

        return current instanceof AuthenticatedUser user
            && user.getUserId().equals(principal.getUserId())
            && user.isEnabled()
            && user.isPlatformAdmin() == principal.isPlatformAdmin()
            && user.getCredentialsFingerprint().equals(principal.getCredentialsFingerprint());
    }
}
