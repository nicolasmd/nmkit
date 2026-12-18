package com.aiplatform.middleware.application.port.in.organization.get;

import com.aiplatform.middleware.application.port.in.organization.OrganizationView;

public interface GetOrganizationUseCase {

    OrganizationView execute(
        GetOrganizationQuery query
    );
}
