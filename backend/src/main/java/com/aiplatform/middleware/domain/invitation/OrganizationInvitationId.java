package com.aiplatform.middleware.domain.invitation;

import java.util.Objects;
import java.util.UUID;

public record OrganizationInvitationId(UUID value) {

    public OrganizationInvitationId {
        Objects.requireNonNull(value, "Invitation id is required");
    }

    public static OrganizationInvitationId generate() {
        return new OrganizationInvitationId(UUID.randomUUID());
    }

    public static OrganizationInvitationId from(UUID value) {
        return new OrganizationInvitationId(value);
    }
}
