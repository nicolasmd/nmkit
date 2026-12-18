package com.aiplatform.middleware.application.port.in.organization.getmine;

public interface GetMyOrganizationsUseCase {
    
    GetMyOrganizationsResult execute(
        GetMyOrganizationsQuery query
    );
}
