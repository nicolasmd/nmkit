package com.aiplatform.middleware.application.port.in.organization.get;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization to read
 * @param requesterId    user asking for it; must be an active member
 */
public record GetOrganizationQuery(
    OrganizationId organizationId,
    UserId requesterId
) {}
