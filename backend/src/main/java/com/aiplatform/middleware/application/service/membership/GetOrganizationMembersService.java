package com.aiplatform.middleware.application.service.membership;

import java.util.List;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.list.GetOrganizationMembersQuery;
import com.aiplatform.middleware.application.port.in.organization.member.list.GetOrganizationMembersUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;

/**
 * Lists the members of an organization, suspended ones included, so that
 * administrators can find them to reactivate them. Any active member may
 * read the list; a non-member gets "not found".
 */
public class GetOrganizationMembersService implements GetOrganizationMembersUseCase {

    private final OrganizationAccessPolicy accessPolicy;
    private final OrganizationMembershipRepository membershipRepository;
    private final OrganizationMemberViews memberViews;

    public GetOrganizationMembersService(
        OrganizationAccessPolicy accessPolicy,
        OrganizationMembershipRepository membershipRepository,
        OrganizationMemberViews memberViews
    ) {
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.memberViews = Objects.requireNonNull(memberViews);
    }

    @Override
    public List<OrganizationMemberView> execute(GetOrganizationMembersQuery query) {
        accessPolicy.requireActiveMember(query.organizationId(), query.requesterId());

        return memberViews.of(membershipRepository.findByOrganizationId(query.organizationId()));
    }
}
