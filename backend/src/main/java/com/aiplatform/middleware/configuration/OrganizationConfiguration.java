package com.aiplatform.middleware.configuration;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.activate.ActivateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.deactivate.DeactivateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.get.GetOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.getmine.GetMyOrganizationsUseCase;
import com.aiplatform.middleware.application.port.in.organization.update.UpdateOrganizationUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.service.organization.ActivateOrganizationService;
import com.aiplatform.middleware.application.service.organization.CreateOrganizationService;
import com.aiplatform.middleware.application.service.organization.DeactivateOrganizationService;
import com.aiplatform.middleware.application.service.organization.GetMyOrganizationsService;
import com.aiplatform.middleware.application.service.organization.GetOrganizationService;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.organization.UpdateOrganizationService;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalActivateOrganization;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalCreateOrganization;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalDeactivateOrganization;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalUpdateOrganization;

/**
 * Organizations seen by their members: creation, reading, update,
 * activation and deactivation, and the access policy shared with the member
 * and invitation use cases. Reads run without a transaction; writes get a
 * {@code @Primary} transactional wrapper.
 */
@Configuration
public class OrganizationConfiguration {

    @Bean
    public OrganizationAccessPolicy organizationAccessPolicy(
        OrganizationMembershipRepository organizationMembershipRepository,
        OrganizationRepository organizationRepository
    ) {
        return new OrganizationAccessPolicy(
            organizationMembershipRepository,
            organizationRepository
        );
    }

    @Bean
    public CreateOrganizationService createOrganizationService(
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository organizationMembershipRepository,
        EmailVerificationPolicy emailVerificationPolicy,
        Clock clock
    ) {
        return new CreateOrganizationService(
            organizationRepository,
            organizationMembershipRepository,
            emailVerificationPolicy,
            clock
        );
    }

    @Bean
    @Primary
    public CreateOrganizationUseCase createOrganizationUseCase(
        CreateOrganizationService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalCreateOrganization(
            service,
            transactionTemplate
        );
    }

    @Bean
    public GetOrganizationUseCase getOrganizationUseCase(
        OrganizationRepository organizationRepository,
        OrganizationAccessPolicy organizationAccessPolicy
    ) {
        return new GetOrganizationService(
            organizationRepository,
            organizationAccessPolicy
        );
    }

    @Bean
    public GetMyOrganizationsUseCase getMyOrganizationsUseCase(
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository organizationMembershipRepository
    ) {
        return new GetMyOrganizationsService(
            organizationRepository,
            organizationMembershipRepository
        );
    }

    @Bean
    public UpdateOrganizationService updateOrganizationService(
        OrganizationRepository organizationRepository,
        OrganizationAccessPolicy organizationAccessPolicy,
        Clock clock
    ) {
        return new UpdateOrganizationService(
            organizationRepository,
            organizationAccessPolicy,
            clock
        );
    }

    @Bean
    @Primary
    public UpdateOrganizationUseCase updateOrganizationUseCase(
        UpdateOrganizationService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalUpdateOrganization(
            service,
            transactionTemplate
        );
    }

    @Bean
    public ActivateOrganizationService activateOrganizationService(
        OrganizationRepository organizationRepository,
        OrganizationAccessPolicy organizationAccessPolicy,
        Clock clock
    ) {
        return new ActivateOrganizationService(
            organizationRepository,
            organizationAccessPolicy,
            clock
        );
    }

    @Bean
    @Primary
    public ActivateOrganizationUseCase activateOrganizationUseCase(
        ActivateOrganizationService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalActivateOrganization(
            service,
            transactionTemplate
        );
    }

    @Bean
    public DeactivateOrganizationService deactivateOrganizationService(
        OrganizationRepository organizationRepository,
        OrganizationAccessPolicy organizationAccessPolicy,
        Clock clock
    ) {
        return new DeactivateOrganizationService(
            organizationRepository,
            organizationAccessPolicy,
            clock
        );
    }

    @Bean
    @Primary
    public DeactivateOrganizationUseCase deactivateOrganizationUseCase(
        DeactivateOrganizationService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalDeactivateOrganization(
            service,
            transactionTemplate
        );
    }
}
