package com.aiplatform.middleware.application.port.in.organization.update;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization to update
 * @param requesterId    user asking for it; must be an active member
 * @param name           new name, validated by the domain
 */
public record UpdateOrganizationCommand(
    OrganizationId organizationId,
    UserId requesterId,
    String name
) {}
