package com.aiplatform.middleware.application.port.in.organization.member.reactivate;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;

public interface ReactivateOrganizationMemberUseCase {

    OrganizationMemberView execute(ReactivateOrganizationMemberCommand command);
}
