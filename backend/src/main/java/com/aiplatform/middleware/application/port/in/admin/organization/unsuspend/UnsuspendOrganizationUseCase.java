package com.aiplatform.middleware.application.port.in.admin.organization.unsuspend;

import com.aiplatform.middleware.application.port.in.organization.OrganizationView;

/**
 * Lifts the suspension of an organization (platform administrators only);
 * the organization becomes {@code ACTIVE} again.
 */
public interface UnsuspendOrganizationUseCase {

    OrganizationView execute(UnsuspendOrganizationCommand command);
}
