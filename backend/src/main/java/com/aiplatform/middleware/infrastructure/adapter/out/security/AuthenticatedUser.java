package com.aiplatform.middleware.infrastructure.adapter.out.security;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Spring Security principal for a logged-in user.
 * <p>
 * A platform administrator gets the {@value #PLATFORM_ADMIN_AUTHORITY}
 * authority, used by the URL guard on {@code /api/admin/**}. Admin use cases
 * still re-check the role in the database (the session may predate a revocation).
 * <p>
 * The principal is stored in the HTTP session. The password hash is only
 * needed while authenticating: it is erased afterwards
 * ({@link CredentialsContainer}), and the session keeps a fingerprint of it
 * instead. {@code SessionRevalidationFilter} compares this fingerprint with
 * the database on each request: once the password changes, sessions opened
 * with the old one stop working.
 */
public final class AuthenticatedUser implements UserDetails, CredentialsContainer {

    /** Role name for {@code hasRole(...)}; Spring adds the {@code ROLE_} prefix. */
    public static final String PLATFORM_ADMIN_ROLE = "PLATFORM_ADMIN";
    public static final String PLATFORM_ADMIN_AUTHORITY = "ROLE_" + PLATFORM_ADMIN_ROLE;

    private final UserId userId;
    private final Email email;
    private final String credentialsFingerprint;
    private final boolean active;
    private String passwordHash;
    private final boolean platformAdmin;

    public AuthenticatedUser(
        UserId userId,
        Email email,
        String passwordHash,
        boolean active
    ) {
        this(userId, email, passwordHash, active, false);
    }

    public AuthenticatedUser(
        UserId userId,
        Email email,
        String passwordHash,
        boolean active,
        boolean platformAdmin
    ) {
        this.userId = Objects.requireNonNull(userId, "User id is required");
        this.email = Objects.requireNonNull(email, "Email is required");
        this.passwordHash = Objects.requireNonNull(passwordHash, "Password hash is required");
        this.credentialsFingerprint = SecretTokens.hashOf(passwordHash);
        this.active = active;
        this.platformAdmin = platformAdmin;
    }

    public UserId getUserId() {
        return this.userId;
    }

    public Email getEmail() {
        return this.email;
    }

    @Override
    public String getUsername() {
        return this.email.value();
    }

    @Override
    public String getPassword() {
        return this.passwordHash;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return this.platformAdmin
            ? List.of(new SimpleGrantedAuthority(PLATFORM_ADMIN_AUTHORITY))
            : List.of();
    }

    /** SHA-256 of the password hash: changes whenever the password changes. */
    public String getCredentialsFingerprint() {
        return this.credentialsFingerprint;
    }

    /** Called by Spring Security once authenticated: the hash is not kept in the session. */
    @Override
    public void eraseCredentials() {
        this.passwordHash = null;
    }

    public boolean isPlatformAdmin() {
        return this.platformAdmin;
    }

    @Override
    public boolean isEnabled() {
        return this.active;
    }

    @Override
    public String toString() {
        return "AuthenticatedUser[userId=" + this.userId.value()
            + ", active=" + this.active
            + ", platformAdmin=" + this.platformAdmin + "]";
    }
}
