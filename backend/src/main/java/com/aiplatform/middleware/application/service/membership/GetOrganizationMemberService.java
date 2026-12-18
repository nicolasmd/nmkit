package com.aiplatform.middleware.application.service.membership;

import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.OrganizationMemberNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.get.GetOrganizationMemberQuery;
import com.aiplatform.middleware.application.port.in.organization.member.get.GetOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.domain.access.OrganizationMembership;

/**
 * Reads one member of an organization (active or suspended). Any active
 * member may read it; a non-member gets "organization not found".
 */
public class GetOrganizationMemberService implements GetOrganizationMemberUseCase {

    private final OrganizationAccessPolicy accessPolicy;
    private final OrganizationMembershipRepository membershipRepository;
    private final OrganizationMemberViews memberViews;

    public GetOrganizationMemberService(
        OrganizationAccessPolicy accessPolicy,
        OrganizationMembershipRepository membershipRepository,
        OrganizationMemberViews memberViews
    ) {
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.memberViews = Objects.requireNonNull(memberViews);
    }

    @Override
    public OrganizationMemberView execute(GetOrganizationMemberQuery query) {
        accessPolicy.requireActiveMember(query.organizationId(), query.requesterId());

        OrganizationMembership membership = membershipRepository
            .findByOrganizationIdAndUserId(query.organizationId(), query.userId())
            .orElseThrow(() -> new OrganizationMemberNotFoundException(query.organizationId(), query.userId()));

        return memberViews.of(membership);
    }
}
