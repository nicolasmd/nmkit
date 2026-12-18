package com.aiplatform.middleware.application.service.organization;

import java.time.Clock;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.update.UpdateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.update.UpdateOrganizationUseCase;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;

/**
 * Updates the descriptive information of an organization (currently its
 * name; address, sector... will be added here). Status changes have their
 * own use cases. Only its active administrators may do so
 * (see {@link OrganizationAccessPolicy#requireManageableOrganization}).
 */
public class UpdateOrganizationService implements UpdateOrganizationUseCase {

    private final OrganizationRepository organizationRepository;
    private final OrganizationAccessPolicy accessPolicy;
    private final Clock clock;

    public UpdateOrganizationService(
        OrganizationRepository organizationRepository,
        OrganizationAccessPolicy accessPolicy,
        Clock clock
    ) {
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public OrganizationView execute(UpdateOrganizationCommand command) {
        OrganizationId organizationId = command.organizationId();

        Organization organization =
            accessPolicy.requireManageableOrganization(organizationId, command.requesterId());

        // One domain method per field; save only if at least one changed.
        // With more fields: boolean changed = organization.rename(...) | organization.relocate(...);
        //   (non-short-circuit | so that every method is called)
        boolean changed = organization.rename(command.name(), clock.instant());

        if (changed) {
            organizationRepository.save(organization);
        }

        return OrganizationView.from(organization);
    }
}
