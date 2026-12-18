package com.aiplatform.middleware.application.port.in.organization.member.list;

import java.util.List;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;

public interface GetOrganizationMembersUseCase {

    /**
     * @return every member of the organization, active or suspended,
     *         ordered by membership date
     */
    List<OrganizationMemberView> execute(GetOrganizationMembersQuery query);
}
