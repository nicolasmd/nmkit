package com.aiplatform.middleware.domain.organization;

import java.util.Objects;
import java.util.UUID;

public record OrganizationId(UUID value) {

    public OrganizationId {
        Objects.requireNonNull(
            value,
            "Organization id is required"
        );
    }

    public static OrganizationId generate() {
        return new OrganizationId(UUID.randomUUID());
    }

    public static OrganizationId from(UUID value) {
        return new OrganizationId(value);
    }
}