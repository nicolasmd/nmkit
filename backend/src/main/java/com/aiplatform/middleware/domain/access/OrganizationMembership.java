package com.aiplatform.middleware.domain.access;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

import java.time.Instant;
import java.util.Objects;

public final class OrganizationMembership {

    private final OrganizationId organizationId;
    private final UserId userId;
    private final Instant createdAt;

    private OrganizationRole role;
    private MembershipStatus status;
    private Instant updatedAt;

    private OrganizationMembership(
        OrganizationId organizationId,
        UserId userId,
        OrganizationRole role,
        MembershipStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.organizationId = Objects.requireNonNull(organizationId);
        this.userId = Objects.requireNonNull(userId);
        this.role = Objects.requireNonNull(role);
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static OrganizationMembership create(
        OrganizationId organizationId,
        UserId userId,
        OrganizationRole role,
        Instant now
    ) {
        Objects.requireNonNull(now);

        return new OrganizationMembership(
            organizationId,
            userId,
            role,
            MembershipStatus.ACTIVE,
            now,
            now
        );
    }

    public static OrganizationMembership reconstitute(
        OrganizationId organizationId,
        UserId userId,
        OrganizationRole role,
        MembershipStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        return new OrganizationMembership(
            organizationId,
            userId,
            role,
            status,
            createdAt,
            updatedAt
        );
    }

    /**
     * @return {@code true} if the role changed, {@code false} if it already had this value
     */
    public boolean changeRole(
        OrganizationRole role,
        Instant now
    ) {
        Objects.requireNonNull(role);
        Objects.requireNonNull(now);

        if (this.role == role) {
            return false;
        }

        this.role = role;
        this.updatedAt = now;
        return true;
    }

    /**
     * @return {@code true} if the membership was suspended, {@code false} if it already was
     */
    public boolean suspend(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == MembershipStatus.SUSPENDED) {
            return false;
        }

        this.status = MembershipStatus.SUSPENDED;
        this.updatedAt = now;
        return true;
    }

    /**
     * @return {@code true} if the membership was reactivated, {@code false} if it was already active
     */
    public boolean reactivate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == MembershipStatus.ACTIVE) {
            return false;
        }

        this.status = MembershipStatus.ACTIVE;
        this.updatedAt = now;
        return true;
    }

    public boolean isActive() {
        return this.status == MembershipStatus.ACTIVE;
    }

    public boolean isAdministrator() {
        return this.isActive()
            && this.role == OrganizationRole.ADMIN;
    }

    public OrganizationId getOrganizationId() {
        return this.organizationId;
    }

    public UserId getUserId() {
        return this.userId;
    }

    public OrganizationRole getRole() {
        return this.role;
    }

    public MembershipStatus getStatus() {
        return this.status;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }
}