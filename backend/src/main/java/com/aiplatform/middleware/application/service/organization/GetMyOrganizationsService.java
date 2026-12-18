package com.aiplatform.middleware.application.service.organization;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.aiplatform.middleware.application.port.in.organization.getmine.GetMyOrganizationsQuery;
import com.aiplatform.middleware.application.port.in.organization.getmine.GetMyOrganizationsResult;
import com.aiplatform.middleware.application.port.in.organization.getmine.GetMyOrganizationsUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;

public class GetMyOrganizationsService implements GetMyOrganizationsUseCase {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository organizationMembershipRepository;

    public GetMyOrganizationsService(
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository organizationMembershipRepository
    ) {
        this.organizationRepository = organizationRepository;
        this.organizationMembershipRepository = organizationMembershipRepository;
    }

    @Override
    public GetMyOrganizationsResult execute(GetMyOrganizationsQuery query) {
        List<OrganizationMembership> memberships = organizationMembershipRepository
            .findByUserId(query.requesterId())
            .stream()
            .filter(OrganizationMembership::isActive)
            .toList();

        Map<OrganizationId, Organization> organizations = organizationRepository
            .findAllByIds(
                memberships
                    .stream()
                    .map(OrganizationMembership::getOrganizationId)
                    .toList()
            )
            .stream()
            .collect(Collectors.toMap(Organization::getId, o -> o));

        List<GetMyOrganizationsResult.Item> items = memberships.stream()
            .filter(m -> organizations.containsKey(m.getOrganizationId()))
            .map(m -> GetMyOrganizationsResult.Item.from(
                organizations.get(m.getOrganizationId()), m)
            )
            .toList();

        return new GetMyOrganizationsResult(items);
    }
    
}
