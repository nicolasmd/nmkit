package com.aiplatform.middleware.application.port.in.organization.deactivate;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization to deactivate
 * @param requesterId    user asking for it; must be an active ADMIN of the organization
 */
public record DeactivateOrganizationCommand(
    OrganizationId organizationId,
    UserId requesterId
) {
}
