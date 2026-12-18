package com.aiplatform.middleware.application.port.in.organization.deactivate;

import com.aiplatform.middleware.application.port.in.organization.OrganizationView;

public interface DeactivateOrganizationUseCase {
    
    OrganizationView execute(
        DeactivateOrganizationCommand command
    );
}
