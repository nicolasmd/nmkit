package com.aiplatform.middleware.application.port.in.admin.organization.suspend;

import java.util.Objects;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization to suspend
 * @param requesterId    platform administrator performing the action
 */
public record SuspendOrganizationCommand(OrganizationId organizationId, UserId requesterId) {

    public SuspendOrganizationCommand {
        Objects.requireNonNull(organizationId, "Organization id is required");
        Objects.requireNonNull(requesterId, "Requester id is required");
    }
}
