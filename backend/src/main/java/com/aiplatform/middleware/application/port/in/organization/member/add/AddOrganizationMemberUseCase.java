package com.aiplatform.middleware.application.port.in.organization.member.add;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;

public interface AddOrganizationMemberUseCase {

    OrganizationMemberView execute(
        AddOrganizationMemberCommand command
    );
}