package com.aiplatform.middleware.domain.user;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.aiplatform.middleware.domain.shared.SecretTokens;

/**
 * Proof that whoever holds the raw token received the verification email.
 *
 * <p>Only the SHA-256 hash of the raw token is kept: the raw value exists in
 * the email link only, so a database leak does not allow verifying accounts.
 * A plain (unsalted) hash is enough because the raw token is 256 random bits,
 * which cannot be brute-forced.
 */
public final class EmailVerificationToken {

    private final UUID id;
    private final UserId userId;
    private final String tokenHash;
    private final Instant createdAt;
    private final Instant expiresAt;
    private Instant usedAt;

    private EmailVerificationToken(
        UUID id,
        UserId userId,
        String tokenHash,
        Instant createdAt,
        Instant expiresAt,
        Instant usedAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.userId = Objects.requireNonNull(userId);
        this.tokenHash = Objects.requireNonNull(tokenHash);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.expiresAt = Objects.requireNonNull(expiresAt);
        this.usedAt = usedAt;

        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("Token must expire after its creation");
        }
    }

    /** New token for the given raw value, valid for {@code validity}. */
    public static EmailVerificationToken issue(UserId userId, String rawToken, Instant now, Duration validity) {
        Objects.requireNonNull(now);
        Objects.requireNonNull(validity);

        return new EmailVerificationToken(
            UUID.randomUUID(),
            userId,
            hashOf(rawToken),
            now,
            now.plus(validity),
            null
        );
    }

    public static EmailVerificationToken reconstitute(
        UUID id,
        UserId userId,
        String tokenHash,
        Instant createdAt,
        Instant expiresAt,
        Instant usedAt
    ) {
        return new EmailVerificationToken(id, userId, tokenHash, createdAt, expiresAt, usedAt);
    }

    /** SHA-256 of the raw token, hex encoded: the lookup key in the database. */
    public static String hashOf(String rawToken) {
        return SecretTokens.hashOf(rawToken);
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    /**
     * Consumes the token.
     *
     * @throws IllegalStateException if it is already used or expired
     */
    public void markUsed(Instant now) {
        Objects.requireNonNull(now);
        if (isUsed()) {
            throw new IllegalStateException("Token already used");
        }
        if (isExpired(now)) {
            throw new IllegalStateException("Token expired");
        }
        this.usedAt = now;
    }

    public UUID getId() { return id; }
    public UserId getUserId() { return userId; }
    public String getTokenHash() { return tokenHash; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Optional<Instant> getUsedAt() { return Optional.ofNullable(usedAt); }
}
