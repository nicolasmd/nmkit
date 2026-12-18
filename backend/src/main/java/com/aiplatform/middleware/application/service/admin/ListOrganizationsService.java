package com.aiplatform.middleware.application.service.admin;

import java.util.List;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.organization.list.ListOrganizationsQuery;
import com.aiplatform.middleware.application.port.in.admin.organization.list.ListOrganizationsResult;
import com.aiplatform.middleware.application.port.in.admin.organization.list.ListOrganizationsUseCase;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;

/**
 * Lists every organization, newest first, one page at a time.
 * Platform administrators only (see {@link PlatformAccessPolicy}).
 */
public class ListOrganizationsService implements ListOrganizationsUseCase {

    private final OrganizationRepository organizationRepository;
    private final PlatformAccessPolicy platformAccessPolicy;

    public ListOrganizationsService(
        OrganizationRepository organizationRepository,
        PlatformAccessPolicy platformAccessPolicy
    ) {
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
    }

    @Override
    public ListOrganizationsResult execute(ListOrganizationsQuery query) {
        platformAccessPolicy.requirePlatformAdmin(query.requesterId());

        List<OrganizationView> items = organizationRepository.findPage(query.page(), query.size())
            .stream()
            .map(OrganizationView::from)
            .toList();

        return new ListOrganizationsResult(
            items,
            query.page(),
            query.size(),
            organizationRepository.count()
        );
    }
}
