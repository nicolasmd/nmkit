package com.aiplatform.middleware.application.port.in.admin.organization.get;

import java.util.Objects;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param organizationId organization to show
 * @param requesterId    platform administrator asking for it
 */
public record GetOrganizationDetailsQuery(OrganizationId organizationId, UserId requesterId) {

    public GetOrganizationDetailsQuery {
        Objects.requireNonNull(organizationId, "Organization id is required");
        Objects.requireNonNull(requesterId, "Requester id is required");
    }
}
