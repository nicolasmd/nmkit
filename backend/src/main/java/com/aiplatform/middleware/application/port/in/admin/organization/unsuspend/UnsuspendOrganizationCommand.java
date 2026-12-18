package com.aiplatform.middleware.application.port.in.admin.organization.unsuspend;

import java.util.Objects;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization to unsuspend
 * @param requesterId    platform administrator performing the action
 */
public record UnsuspendOrganizationCommand(OrganizationId organizationId, UserId requesterId) {

    public UnsuspendOrganizationCommand {
        Objects.requireNonNull(organizationId, "Organization id is required");
        Objects.requireNonNull(requesterId, "Requester id is required");
    }
}
