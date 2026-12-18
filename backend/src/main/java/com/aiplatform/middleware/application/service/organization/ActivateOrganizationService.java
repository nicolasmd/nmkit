package com.aiplatform.middleware.application.service.organization;

import java.time.Clock;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.activate.ActivateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.activate.ActivateOrganizationUseCase;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;

/**
 * Activates an organization. Only its active administrators may do so
 * (see {@link OrganizationAccessPolicy#requireManageableOrganization}).
 */
public class ActivateOrganizationService implements ActivateOrganizationUseCase {

    private final OrganizationRepository organizationRepository;
    private final OrganizationAccessPolicy accessPolicy;
    private final Clock clock;

    public ActivateOrganizationService(
        OrganizationRepository organizationRepository,
        OrganizationAccessPolicy accessPolicy,
        Clock clock
    ) {
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public OrganizationView execute(ActivateOrganizationCommand command) {
        OrganizationId organizationId = command.organizationId();

        Organization organization =
            accessPolicy.requireManageableOrganization(organizationId, command.requesterId());

        // Already active: nothing changed, no need to write
        if (organization.activate(clock.instant())) {
            organizationRepository.save(organization);
        }

        return OrganizationView.from(organization);
    }
}
