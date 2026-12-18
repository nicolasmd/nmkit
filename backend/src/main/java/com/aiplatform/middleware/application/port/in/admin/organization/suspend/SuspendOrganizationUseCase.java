package com.aiplatform.middleware.application.port.in.admin.organization.suspend;

import com.aiplatform.middleware.application.port.in.organization.OrganizationView;

/**
 * Suspends an organization (platform administrators only). Its administrators
 * can no longer modify it until the suspension is lifted.
 */
public interface SuspendOrganizationUseCase {

    OrganizationView execute(SuspendOrganizationCommand command);
}
