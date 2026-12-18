package com.aiplatform.middleware.application.port.in.organization.create;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param name      organization name
 * @param creatorId user creating the organization; becomes its first ADMIN
 */
public record CreateOrganizationCommand(
    String name,
    UserId creatorId
) {
}
