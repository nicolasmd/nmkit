package com.aiplatform.middleware.configuration;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.changerole.ChangeOrganizationMemberRoleUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.reactivate.ReactivateOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.suspend.SuspendOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.membership.AddOrganizationMemberService;
import com.aiplatform.middleware.application.service.membership.ChangeOrganizationMemberRoleService;
import com.aiplatform.middleware.application.service.membership.GetOrganizationMemberService;
import com.aiplatform.middleware.application.service.membership.GetOrganizationMembersService;
import com.aiplatform.middleware.application.service.membership.OrganizationMemberViews;
import com.aiplatform.middleware.application.service.membership.ReactivateOrganizationMemberService;
import com.aiplatform.middleware.application.service.membership.SuspendOrganizationMemberService;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalAddOrganizationMember;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalChangeOrganizationMemberRole;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalReactivateOrganizationMember;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalSuspendOrganizationMember;

/**
 * Use cases on the members of an organization. Reads run without a
 * transaction, like the other read use cases; writes get a {@code @Primary}
 * transactional wrapper, required by the organization row lock.
 */
@Configuration
public class OrganizationMemberConfiguration {

    @Bean
    public AddOrganizationMemberService addOrganizationMemberService(
        OrganizationAccessPolicy organizationAccessPolicy,
        EmailVerificationPolicy emailVerificationPolicy,
        UserRepository userRepository,
        OrganizationMembershipRepository organizationMembershipRepository,
        Clock clock
    ) {
        return new AddOrganizationMemberService(
            organizationAccessPolicy,
            emailVerificationPolicy,
            userRepository,
            organizationMembershipRepository,
            clock
        );
    }

    @Bean
    @Primary
    public AddOrganizationMemberUseCase addOrganizationMemberUseCase(
        AddOrganizationMemberService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalAddOrganizationMember(
            service,
            transactionTemplate
        );
    }

    @Bean
    public OrganizationMemberViews organizationMemberViews(UserRepository userRepository) {
        return new OrganizationMemberViews(userRepository);
    }

    @Bean
    public GetOrganizationMembersService getOrganizationMembersService(
        OrganizationAccessPolicy accessPolicy,
        OrganizationMembershipRepository membershipRepository,
        OrganizationMemberViews memberViews
    ) {
        return new GetOrganizationMembersService(accessPolicy, membershipRepository, memberViews);
    }

    @Bean
    public GetOrganizationMemberService getOrganizationMemberService(
        OrganizationAccessPolicy accessPolicy,
        OrganizationMembershipRepository membershipRepository,
        OrganizationMemberViews memberViews
    ) {
        return new GetOrganizationMemberService(accessPolicy, membershipRepository, memberViews);
    }

    @Bean
    public ChangeOrganizationMemberRoleService changeOrganizationMemberRoleService(
        OrganizationAccessPolicy accessPolicy,
        EmailVerificationPolicy emailVerificationPolicy,
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository membershipRepository,
        OrganizationMemberViews memberViews,
        Clock clock
    ) {
        return new ChangeOrganizationMemberRoleService(
            accessPolicy, emailVerificationPolicy, organizationRepository,
            membershipRepository, memberViews, clock
        );
    }

    @Bean
    @Primary
    public ChangeOrganizationMemberRoleUseCase changeOrganizationMemberRoleUseCase(
        ChangeOrganizationMemberRoleService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalChangeOrganizationMemberRole(service, transactionTemplate);
    }

    @Bean
    public SuspendOrganizationMemberService suspendOrganizationMemberService(
        OrganizationAccessPolicy accessPolicy,
        EmailVerificationPolicy emailVerificationPolicy,
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository membershipRepository,
        OrganizationMemberViews memberViews,
        Clock clock
    ) {
        return new SuspendOrganizationMemberService(
            accessPolicy, emailVerificationPolicy, organizationRepository,
            membershipRepository, memberViews, clock
        );
    }

    @Bean
    @Primary
    public SuspendOrganizationMemberUseCase suspendOrganizationMemberUseCase(
        SuspendOrganizationMemberService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalSuspendOrganizationMember(service, transactionTemplate);
    }

    @Bean
    public ReactivateOrganizationMemberService reactivateOrganizationMemberService(
        OrganizationAccessPolicy accessPolicy,
        EmailVerificationPolicy emailVerificationPolicy,
        OrganizationMembershipRepository membershipRepository,
        OrganizationMemberViews memberViews,
        Clock clock
    ) {
        return new ReactivateOrganizationMemberService(
            accessPolicy, emailVerificationPolicy, membershipRepository, memberViews, clock
        );
    }

    @Bean
    @Primary
    public ReactivateOrganizationMemberUseCase reactivateOrganizationMemberUseCase(
        ReactivateOrganizationMemberService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalReactivateOrganizationMember(service, transactionTemplate);
    }
}
