package com.aiplatform.middleware.domain.user;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public final class User {
    
    private final UserId id;
    private Email email;
    private final Instant createdAt;

    private String firstName;
    private String lastName;

    private UserStatus status;
    private PlatformRole platformRole;
    private Instant emailVerifiedAt;
    private Instant marketingEmailsUnsubscribedAt;
    private Instant updatedAt;

    private User(
            UserId id,
            Email email,
            String firstName,
            String lastName,
            UserStatus status,
            PlatformRole platformRole,
            Instant emailVerifiedAt,
            Instant marketingEmailsUnsubscribedAt,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.email = Objects.requireNonNull(email);
        this.status = Objects.requireNonNull(status);
        this.platformRole = platformRole;
        this.emailVerifiedAt = emailVerifiedAt;
        this.marketingEmailsUnsubscribedAt = marketingEmailsUnsubscribedAt;
        this.firstName = normalizeName(firstName);
        this.lastName = normalizeName(lastName);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static User create(
            Email email,
            String firstName,
            String lastName,
            Instant now
    ) {
        Objects.requireNonNull(now);

        return new User(
                UserId.generate(),
                email,
                firstName,
                lastName,
                UserStatus.ACTIVE,
                null,
                null,
                null,
                now,
                now
        );
    }

    public static User reconstitute(
        UserId id,
        Email email,
        String firstName,
        String lastName,
        UserStatus status,
        PlatformRole platformRole,
        Instant emailVerifiedAt,
        Instant marketingEmailsUnsubscribedAt,
        Instant createdAt,
        Instant updatedAt
    ) {
        return new User(
            id,
            email,
            firstName,
            lastName,
            status,
            platformRole,
            emailVerifiedAt,
            marketingEmailsUnsubscribedAt,
            createdAt,
            updatedAt
        );
    }

    public void deactivate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == UserStatus.INACTIVE) {
            return;
        }

        this.status = UserStatus.INACTIVE;
        this.updatedAt = now;
    }

    public void reactivate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == UserStatus.ACTIVE) {
            return;
        }

        this.status = UserStatus.ACTIVE;
        this.updatedAt = now;
    }

    /**
     * Blocks the account (platform administration): it can no longer log in
     * and its sessions are closed on their next request.
     *
     * @return {@code false} if the account was already suspended (nothing changed)
     * @throws IllegalStateException if the account is closed ({@code INACTIVE})
     */
    public boolean suspend(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == UserStatus.SUSPENDED) {
            return false;
        }
        if (this.status == UserStatus.INACTIVE) {
            throw new IllegalStateException("A closed account cannot be suspended");
        }

        this.status = UserStatus.SUSPENDED;
        this.updatedAt = now;
        return true;
    }

    /**
     * Lifts a suspension.
     *
     * @return {@code false} if the account was not suspended (nothing changed)
     */
    public boolean unsuspend(Instant now) {
        Objects.requireNonNull(now);

        if (this.status != UserStatus.SUSPENDED) {
            return false;
        }

        this.status = UserStatus.ACTIVE;
        this.updatedAt = now;
        return true;
    }

    public void rename(String firstName, String lastName, Instant now) {
        Objects.requireNonNull(now);
        String normalizedFirstName = normalizeName(firstName);
        String normalizedLastName = normalizeName(lastName);

        if (this.firstName.equals(normalizedFirstName)
                && this.lastName.equals(normalizedLastName)) {
            return;
        }

        this.firstName = normalizedFirstName;
        this.lastName = normalizedLastName;
        this.updatedAt = now;
    }

    /**
     * Grants a platform-wide role.
     *
     * @return {@code false} if the user already had this role (nothing changed)
     */
    public boolean grantPlatformRole(PlatformRole role, Instant now) {
        Objects.requireNonNull(role, "Platform role is required");
        Objects.requireNonNull(now);

        if (this.platformRole == role) {
            return false;
        }

        this.platformRole = role;
        this.updatedAt = now;
        return true;
    }

    /**
     * Removes the platform-wide role, if any.
     *
     * @return {@code false} if the user had no platform role (nothing changed)
     */
    public boolean revokePlatformRole(Instant now) {
        Objects.requireNonNull(now);

        if (this.platformRole == null) {
            return false;
        }

        this.platformRole = null;
        this.updatedAt = now;
        return true;
    }

    /**
     * Records that the user proved they own their email address.
     *
     * @return {@code false} if the email was already verified (nothing changed)
     */
    public boolean verifyEmail(Instant now) {
        Objects.requireNonNull(now);

        if (this.emailVerifiedAt != null) {
            return false;
        }

        this.emailVerifiedAt = now;
        this.updatedAt = now;
        return true;
    }

    /**
     * Replaces the email address, once the user clicked the confirmation link
     * sent to the new one: the new address is therefore verified.
     *
     * @return {@code false} if it is already the user's address (nothing changed)
     */
    public boolean changeEmail(Email newEmail, Instant now) {
        Objects.requireNonNull(newEmail, "Email is required");
        Objects.requireNonNull(now);

        if (this.email.equals(newEmail)) {
            return false;
        }

        this.email = newEmail;
        this.emailVerifiedAt = now;
        this.updatedAt = now;
        return true;
    }

    /**
     * Opts out of marketing emails (onboarding sequence...). Transactional
     * emails (verification, security) are still sent.
     *
     * @return {@code false} if the user was already unsubscribed (nothing changed)
     */
    public boolean unsubscribeFromMarketingEmails(Instant now) {
        Objects.requireNonNull(now);

        if (this.marketingEmailsUnsubscribedAt != null) {
            return false;
        }

        this.marketingEmailsUnsubscribedAt = now;
        this.updatedAt = now;
        return true;
    }

    /**
     * Opts back in to marketing emails.
     *
     * @return {@code false} if the user was not unsubscribed (nothing changed)
     */
    public boolean resubscribeToMarketingEmails(Instant now) {
        Objects.requireNonNull(now);

        if (this.marketingEmailsUnsubscribedAt == null) {
            return false;
        }

        this.marketingEmailsUnsubscribedAt = null;
        this.updatedAt = now;
        return true;
    }

    private static String normalizeName(String value) {
        Objects.requireNonNull(
            value,
            "Name is required"
        );

        String normalizedName = value.trim();

        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException(
                "Name cannot be blank"
            );
        }

        return normalizedName;
    }

    public UserId getId() {
        return this.id;
    }

    public Email getEmail() {
        return this.email;
    }

    public String getFirstName() {
        return this.firstName;
    }

    public String getLastName() {
        return this.lastName;
    }

    public UserStatus getStatus() {
        return this.status;
    }

    public Optional<PlatformRole> getPlatformRole() {
        return Optional.ofNullable(this.platformRole);
    }

    public boolean isPlatformAdmin() {
        return this.platformRole == PlatformRole.PLATFORM_ADMIN;
    }

    public Optional<Instant> getEmailVerifiedAt() {
        return Optional.ofNullable(this.emailVerifiedAt);
    }

    public boolean isEmailVerified() {
        return this.emailVerifiedAt != null;
    }

    public Optional<Instant> getMarketingEmailsUnsubscribedAt() {
        return Optional.ofNullable(this.marketingEmailsUnsubscribedAt);
    }

    /** Opt-out model: true until the user unsubscribes. */
    public boolean acceptsMarketingEmails() {
        return this.marketingEmailsUnsubscribedAt == null;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }

    public boolean isSuspended() {
        return this.status == UserStatus.SUSPENDED;
    }

    public boolean isActive() {
        return this.status == UserStatus.ACTIVE;
    }
}