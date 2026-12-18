package com.aiplatform.middleware.application.port.in.organization.member.get;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;

public interface GetOrganizationMemberUseCase {

    OrganizationMemberView execute(GetOrganizationMemberQuery query);
}
