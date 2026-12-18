package com.aiplatform.middleware.domain.access;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.domain.website.WebsiteId;

import java.time.Instant;
import java.util.Objects;

public final class WebsiteMembership {

    private final OrganizationId organizationId;
    private final WebsiteId websiteId;
    private final UserId userId;
    private final Instant createdAt;

    private WebsiteRole role;
    private MembershipStatus status;
    private Instant updatedAt;

    private WebsiteMembership(
        OrganizationId organizationId,
        WebsiteId websiteId,
        UserId userId,
        WebsiteRole role,
        MembershipStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.organizationId = Objects.requireNonNull(organizationId);
        this.websiteId = Objects.requireNonNull(websiteId);
        this.userId = Objects.requireNonNull(userId);
        this.role = Objects.requireNonNull(role);
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static WebsiteMembership create(
        OrganizationId organizationId,
        WebsiteId websiteId,
        UserId userId,
        WebsiteRole role,
        Instant now
    ) {
        Objects.requireNonNull(now);

        return new WebsiteMembership(
            organizationId,
            websiteId,
            userId,
            role,
            MembershipStatus.ACTIVE,
            now,
            now
        );
    }

    public void changeRole(
        WebsiteRole role,
        Instant now
    ) {
        Objects.requireNonNull(role);
        Objects.requireNonNull(now);

        if (this.role == role) {
            return;
        }

        this.role = role;
        this.updatedAt = now;
    }

    public void suspend(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == MembershipStatus.SUSPENDED) {
            return;
        }

        this.status = MembershipStatus.SUSPENDED;
        this.updatedAt = now;
    }

    public void reactivate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == MembershipStatus.ACTIVE) {
            return;
        }

        this.status = MembershipStatus.ACTIVE;
        this.updatedAt = now;
    }

    public boolean isActive() {
        return this.status == MembershipStatus.ACTIVE;
    }

    public boolean isAdministrator() {
        return this.isActive()
            && this.role == WebsiteRole.ADMIN;
    }

    public OrganizationId getOrganizationId() {
        return this.organizationId;
    }

    public WebsiteId getWebsiteId() {
        return this.websiteId;
    }

    public UserId getUserId() {
        return this.userId;
    }

    public WebsiteRole getRole() {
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