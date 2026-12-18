package com.aiplatform.middleware.application.port.in.organization.member.changerole;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;

public interface ChangeOrganizationMemberRoleUseCase {

    OrganizationMemberView execute(ChangeOrganizationMemberRoleCommand command);
}
