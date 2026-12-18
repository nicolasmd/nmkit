package com.aiplatform.middleware.domain.apiclient;

import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.website.WebsiteId;

import java.time.Instant;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

public final class ApiClientWebsite {

    private final OrganizationId organizationId;
    private final ApiClientId apiClientId;
    private final WebsiteId websiteId;
    private final Instant createdAt;

    private Set<ApiScope> scopes;
    private MembershipStatus status;
    private Instant updatedAt;

    private ApiClientWebsite(
        OrganizationId organizationId,
        ApiClientId apiClientId,
        WebsiteId websiteId,
        Set<ApiScope> scopes,
        MembershipStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.organizationId = Objects.requireNonNull(organizationId);
        this.apiClientId = Objects.requireNonNull(apiClientId);
        this.websiteId = Objects.requireNonNull(websiteId);
        this.scopes = copyScopes(scopes);
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static ApiClientWebsite create(
        OrganizationId organizationId,
        ApiClientId apiClientId,
        WebsiteId websiteId,
        Set<ApiScope> scopes,
        Instant now
    ) {
        Objects.requireNonNull(now);

        return new ApiClientWebsite(
            organizationId,
            apiClientId,
            websiteId,
            scopes,
            MembershipStatus.ACTIVE,
            now,
            now
        );
    }

    public void updateScopes(Set<ApiScope> scopes, Instant now) {
        Objects.requireNonNull(now);

        Set<ApiScope> newScopes = copyScopes(scopes);

        if (this.scopes.equals(newScopes)) {
            return;
        }

        this.scopes = newScopes;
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

    public void activate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == MembershipStatus.ACTIVE) {
            return;
        }

        this.status = MembershipStatus.ACTIVE;
        this.updatedAt = now;
    }

    public boolean hasScope(ApiScope scope) {
        Objects.requireNonNull(scope);

        return this.isActive() && this.scopes.contains(scope);
    }

    public boolean isActive() {
        return this.status == MembershipStatus.ACTIVE;
    }

    private static Set<ApiScope> copyScopes(Set<ApiScope> scopes) {
        Objects.requireNonNull(scopes);

        if (scopes.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                "Scopes cannot contain null values"
            );
        }

        if (scopes.isEmpty()) {
            return Collections.emptySet();
        }

        return Collections.unmodifiableSet(
            EnumSet.copyOf(scopes)
        );
    }

    public OrganizationId getOrganizationId() {
        return this.organizationId;
    }

    public ApiClientId getApiClientId() {
        return this.apiClientId;
    }

    public WebsiteId getWebsiteId() {
        return this.websiteId;
    }

    public Set<ApiScope> getScopes() {
        return this.scopes;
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
