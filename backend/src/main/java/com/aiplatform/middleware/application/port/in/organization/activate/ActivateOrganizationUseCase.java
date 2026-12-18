package com.aiplatform.middleware.application.port.in.organization.activate;

import com.aiplatform.middleware.application.port.in.organization.OrganizationView;

public interface ActivateOrganizationUseCase {
    
    OrganizationView execute(
        ActivateOrganizationCommand command
    );
}
