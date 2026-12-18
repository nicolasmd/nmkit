package com.aiplatform.middleware.domain.apiclient;

import com.aiplatform.middleware.domain.organization.OrganizationId;

import java.time.Instant;
import java.util.Objects;

public final class ApiClient {

    private final ApiClientId id;
    private final OrganizationId organizationId;
    private final Instant createdAt;

    private String name;
    private ApiClientStatus status;
    private Instant updatedAt;

    private ApiClient(
        ApiClientId id,
        OrganizationId organizationId,
        String name,
        ApiClientStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.organizationId = Objects.requireNonNull(organizationId);
        this.name = validateName(name);
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static ApiClient create(
        OrganizationId organizationId,
        String name,
        Instant now
    ) {
        Objects.requireNonNull(now);

        return new ApiClient(
            ApiClientId.generate(),
            organizationId,
            name,
            ApiClientStatus.ACTIVE,
            now,
            now
        );
    }

    public void rename(String name, Instant now) {
        Objects.requireNonNull(now);

        String validatedName = validateName(name);

        if (this.name.equals(validatedName)) {
            return;
        }

        this.name = validatedName;
        this.updatedAt = now;
    }

    public void revoke(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == ApiClientStatus.REVOKED) {
            return;
        }

        this.status = ApiClientStatus.REVOKED;
        this.updatedAt = now;
    }

    public boolean isActive() {
        return this.status == ApiClientStatus.ACTIVE;
    }

    private static String validateName(String name) {
        Objects.requireNonNull(name, "Name is required");

        String normalizedName = name.trim();

        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException(
                "Name cannot be blank"
            );
        }

        return normalizedName;
    }

    public ApiClientId getId() {
        return this.id;
    }

    public OrganizationId getOrganizationId() {
        return this.organizationId;
    }

    public String getName() {
        return this.name;
    }

    public ApiClientStatus getStatus() {
        return this.status;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }
}