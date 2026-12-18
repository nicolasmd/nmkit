package com.aiplatform.middleware.domain.invitation;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Invitation to join an organization, sent by email to an address that may
 * or may not have an account yet.
 *
 * <p>Whoever holds the raw token received the email; only its hash is
 * stored (see {@link SecretTokens}). The invitation can only be accepted by
 * the account with the invited email, once, before it expires.
 */
public final class OrganizationInvitation {

    private final OrganizationInvitationId id;
    private final OrganizationId organizationId;
    private final Email email;
    private final OrganizationRole role;
    private final String tokenHash;
    private final UserId invitedBy;
    private final Instant createdAt;
    private final Instant expiresAt;

    private InvitationStatus status;
    private UserId acceptedBy;
    private Instant updatedAt;

    private OrganizationInvitation(
        OrganizationInvitationId id,
        OrganizationId organizationId,
        Email email,
        OrganizationRole role,
        String tokenHash,
        UserId invitedBy,
        InvitationStatus status,
        UserId acceptedBy,
        Instant createdAt,
        Instant expiresAt,
        Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.organizationId = Objects.requireNonNull(organizationId);
        this.email = Objects.requireNonNull(email);
        this.role = Objects.requireNonNull(role);
        this.tokenHash = Objects.requireNonNull(tokenHash);
        this.invitedBy = Objects.requireNonNull(invitedBy);
        this.status = Objects.requireNonNull(status);
        this.acceptedBy = acceptedBy;
        this.createdAt = Objects.requireNonNull(createdAt);
        this.expiresAt = Objects.requireNonNull(expiresAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);

        if (!expiresAt.isAfter(createdAt)) {
            throw new IllegalArgumentException("Invitation must expire after its creation");
        }
        if ((status == InvitationStatus.ACCEPTED) != (acceptedBy != null)) {
            throw new IllegalArgumentException("Only an accepted invitation has an accepting user");
        }
    }

    /** New pending invitation for the given raw token, valid for {@code validity}. */
    public static OrganizationInvitation issue(
        OrganizationId organizationId,
        Email email,
        OrganizationRole role,
        UserId invitedBy,
        String rawToken,
        Instant now,
        Duration validity
    ) {
        Objects.requireNonNull(now);
        Objects.requireNonNull(validity);

        return new OrganizationInvitation(
            OrganizationInvitationId.generate(),
            organizationId,
            email,
            role,
            SecretTokens.hashOf(rawToken),
            invitedBy,
            InvitationStatus.PENDING,
            null,
            now,
            now.plus(validity),
            now
        );
    }

    public static OrganizationInvitation reconstitute(
        OrganizationInvitationId id,
        OrganizationId organizationId,
        Email email,
        OrganizationRole role,
        String tokenHash,
        UserId invitedBy,
        InvitationStatus status,
        UserId acceptedBy,
        Instant createdAt,
        Instant expiresAt,
        Instant updatedAt
    ) {
        return new OrganizationInvitation(
            id, organizationId, email, role, tokenHash, invitedBy,
            status, acceptedBy, createdAt, expiresAt, updatedAt
        );
    }

    public boolean isPending() {
        return status == InvitationStatus.PENDING;
    }

    /** A pending invitation past its expiry date. */
    public boolean isExpired(Instant now) {
        return isPending() && !now.isBefore(expiresAt);
    }

    /**
     * @throws IllegalStateException if the invitation is not pending or has expired
     */
    public void accept(UserId userId, Instant now) {
        Objects.requireNonNull(userId);
        Objects.requireNonNull(now);
        if (!isPending()) {
            throw new IllegalStateException("Invitation is " + status);
        }
        if (isExpired(now)) {
            throw new IllegalStateException("Invitation expired");
        }
        this.status = InvitationStatus.ACCEPTED;
        this.acceptedBy = userId;
        this.updatedAt = now;
    }

    /**
     * @return {@code true} if the invitation was revoked, {@code false} if it
     *         was no longer pending (already accepted or revoked)
     */
    public boolean revoke(Instant now) {
        Objects.requireNonNull(now);
        if (!isPending()) {
            return false;
        }
        this.status = InvitationStatus.REVOKED;
        this.updatedAt = now;
        return true;
    }

    public OrganizationInvitationId getId() { return id; }
    public OrganizationId getOrganizationId() { return organizationId; }
    public Email getEmail() { return email; }
    public OrganizationRole getRole() { return role; }
    public String getTokenHash() { return tokenHash; }
    public UserId getInvitedBy() { return invitedBy; }
    public InvitationStatus getStatus() { return status; }
    public Optional<UserId> getAcceptedBy() { return Optional.ofNullable(acceptedBy); }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
