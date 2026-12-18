package com.aiplatform.middleware.application.service.organization;

import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.get.GetOrganizationQuery;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.get.GetOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.organization.Organization;

public class GetOrganizationService implements GetOrganizationUseCase {

    private final OrganizationRepository organizationRepository;
    private final OrganizationAccessPolicy accessPolicy;

    public GetOrganizationService(
        OrganizationRepository organizationRepository,
        OrganizationAccessPolicy accessPolicy
    ) {
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
    }

    /**
     * Only active members can read an organization. A non-member gets the
     * same "not found" as for an unknown id, so the API does not reveal
     * which organizations exist.
     */
    @Override
    public OrganizationView execute(GetOrganizationQuery query) {
        accessPolicy.requireActiveMember(query.organizationId(), query.requesterId());

        Organization organization = organizationRepository.findById(query.organizationId())
            .orElseThrow(() -> new OrganizationNotFoundException(query.organizationId()));

        return OrganizationView.from(organization);
    }
}
