package com.aiplatform.middleware.application.port.in.organization.getmine;

import com.aiplatform.middleware.domain.user.UserId;

public record GetMyOrganizationsQuery(
    UserId requesterId
) {}
