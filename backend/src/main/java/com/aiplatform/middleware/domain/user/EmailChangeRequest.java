package com.aiplatform.middleware.domain.user;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.aiplatform.middleware.domain.shared.SecretTokens;

/**
 * Pending change of a user's email address. The account keeps its current
 * address until the link sent to the new one is used: whoever holds the raw
 * token proved they own the new address.
 *
 * <p>Only the SHA-256 hash of the raw token is stored.
 */
public final class EmailChangeRequest {

    private final UUID id;
    private final UserId userId;
    private final Email newEmail;
    private final String tokenHash;
    private final Instant createdAt;
    private final Instant expiresAt;
    private Instant usedAt;

    private EmailChangeRequest(
        UUID id,
        UserId userId,
        Email newEmail,
        String tokenHash,
        Instant createdAt,
        Instant expiresAt,
        Instant usedAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.userId = Objects.requireNonNull(userId);
        this.newEmail = Objects.requireNonNull(newEmail);
        this.tokenHash = Objects.requireNonNull(tokenHash);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.expiresAt = Objects.requireNonNull(expiresAt);
        this.usedAt = usedAt;

        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("Request must expire after its creation");
        }
    }

    /** New request for the given raw token, valid for {@code validity}. */
    public static EmailChangeRequest issue(
        UserId userId,
        Email newEmail,
        String rawToken,
        Instant now,
        Duration validity
    ) {
        Objects.requireNonNull(now);
        Objects.requireNonNull(validity);

        return new EmailChangeRequest(
            UUID.randomUUID(),
            userId,
            newEmail,
            SecretTokens.hashOf(rawToken),
            now,
            now.plus(validity),
            null
        );
    }

    public static EmailChangeRequest reconstitute(
        UUID id,
        UserId userId,
        Email newEmail,
        String tokenHash,
        Instant createdAt,
        Instant expiresAt,
        Instant usedAt
    ) {
        return new EmailChangeRequest(id, userId, newEmail, tokenHash, createdAt, expiresAt, usedAt);
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    /**
     * Consumes the request.
     *
     * @throws IllegalStateException if it is already used or expired
     */
    public void markUsed(Instant now) {
        Objects.requireNonNull(now);
        if (isUsed()) {
            throw new IllegalStateException("Request already used");
        }
        if (isExpired(now)) {
            throw new IllegalStateException("Request expired");
        }
        this.usedAt = now;
    }

    public UUID getId() { return id; }
    public UserId getUserId() { return userId; }
    public Email getNewEmail() { return newEmail; }
    public String getTokenHash() { return tokenHash; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Optional<Instant> getUsedAt() { return Optional.ofNullable(usedAt); }
}
