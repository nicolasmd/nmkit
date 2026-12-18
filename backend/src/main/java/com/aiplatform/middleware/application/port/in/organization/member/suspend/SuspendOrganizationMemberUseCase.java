package com.aiplatform.middleware.application.port.in.organization.member.suspend;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;

public interface SuspendOrganizationMemberUseCase {

    OrganizationMemberView execute(SuspendOrganizationMemberCommand command);
}
