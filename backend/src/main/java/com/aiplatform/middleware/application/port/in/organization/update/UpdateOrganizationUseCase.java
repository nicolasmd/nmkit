package com.aiplatform.middleware.application.port.in.organization.update;

import com.aiplatform.middleware.application.port.in.organization.OrganizationView;

public interface UpdateOrganizationUseCase {
    OrganizationView execute(
        UpdateOrganizationCommand command
    );
}
