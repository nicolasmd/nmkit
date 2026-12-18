package com.aiplatform.middleware.application.port.in.organization.activate;

import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

public record ActivateOrganizationCommand(
    OrganizationId organizationId,
    UserId requesterId
) {    
}
