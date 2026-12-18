package com.aiplatform.middleware.application.port.in.organization.create;

import com.aiplatform.middleware.application.port.in.organization.OrganizationView;

public interface CreateOrganizationUseCase {

    OrganizationView execute(
        CreateOrganizationCommand command
    );
}