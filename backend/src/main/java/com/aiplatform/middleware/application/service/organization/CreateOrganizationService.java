package com.aiplatform.middleware.application.service.organization;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.domain.organization.Organization;

public class CreateOrganizationService implements CreateOrganizationUseCase {
    
    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository organizationMembershipRepository;
    private final EmailVerificationPolicy emailVerificationPolicy;
    private final Clock clock;

    public CreateOrganizationService(
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository organizationMembershipRepository,
        EmailVerificationPolicy emailVerificationPolicy,
        Clock clock
    ) {
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
        this.organizationMembershipRepository = Objects.requireNonNull(organizationMembershipRepository);
        this.emailVerificationPolicy = Objects.requireNonNull(emailVerificationPolicy);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public OrganizationView execute(CreateOrganizationCommand command) {
        Objects.requireNonNull(command.creatorId(), "Creator is required");
        this.emailVerificationPolicy.requireVerified(command.creatorId());

        Instant now = this.clock.instant();

        Organization organization = Organization.create(
            command.name(),
            now
        );
        this.organizationRepository.save(organization);

        // The creator becomes the first administrator, otherwise nobody
        // could access the organization.
        this.organizationMembershipRepository.save(
            OrganizationMembership.create(
                organization.getId(),
                command.creatorId(),
                OrganizationRole.ADMIN,
                now
            )
        );

        return OrganizationView.from(organization);
    }
}
