package com.aiplatform.middleware.configuration;

import java.time.Clock;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.invitation.accept.AcceptOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.in.organization.invitation.create.CreateOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.in.organization.invitation.revoke.RevokeOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.invitation.AcceptOrganizationInvitationService;
import com.aiplatform.middleware.application.service.invitation.CreateOrganizationInvitationService;
import com.aiplatform.middleware.application.service.invitation.GetOrganizationInvitationsService;
import com.aiplatform.middleware.application.service.invitation.LookupOrganizationInvitationService;
import com.aiplatform.middleware.application.service.invitation.RevokeOrganizationInvitationService;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalAcceptOrganizationInvitation;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalCreateOrganizationInvitation;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalRevokeOrganizationInvitation;

/**
 * Invitations to join an organization. Reads (list, lookup) run without a
 * transaction; writes get a {@code @Primary} transactional wrapper, required
 * by the outbox and the row locks.
 */
@Configuration
public class OrganizationInvitationConfiguration {

    @Bean
    public CreateOrganizationInvitationService createOrganizationInvitationService(
        OrganizationAccessPolicy accessPolicy,
        EmailVerificationPolicy emailVerificationPolicy,
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository membershipRepository,
        OrganizationInvitationRepository invitationRepository,
        UserRepository userRepository,
        SecureTokenGenerator tokenGenerator,
        EmailOutbox emailOutbox,
        Clock clock,
        @Value("${app.invitation.token-validity:7d}") Duration validity
    ) {
        return new CreateOrganizationInvitationService(
            accessPolicy, emailVerificationPolicy, organizationRepository, membershipRepository,
            invitationRepository, userRepository, tokenGenerator, emailOutbox, clock, validity
        );
    }

    @Bean
    @Primary
    public CreateOrganizationInvitationUseCase createOrganizationInvitationUseCase(
        CreateOrganizationInvitationService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalCreateOrganizationInvitation(service, transactionTemplate);
    }

    @Bean
    public GetOrganizationInvitationsService getOrganizationInvitationsService(
        OrganizationAccessPolicy accessPolicy,
        OrganizationInvitationRepository invitationRepository,
        Clock clock
    ) {
        return new GetOrganizationInvitationsService(accessPolicy, invitationRepository, clock);
    }

    @Bean
    public RevokeOrganizationInvitationService revokeOrganizationInvitationService(
        OrganizationAccessPolicy accessPolicy,
        EmailVerificationPolicy emailVerificationPolicy,
        OrganizationInvitationRepository invitationRepository,
        Clock clock
    ) {
        return new RevokeOrganizationInvitationService(accessPolicy, emailVerificationPolicy, invitationRepository, clock);
    }

    @Bean
    @Primary
    public RevokeOrganizationInvitationUseCase revokeOrganizationInvitationUseCase(
        RevokeOrganizationInvitationService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalRevokeOrganizationInvitation(service, transactionTemplate);
    }

    @Bean
    public LookupOrganizationInvitationService lookupOrganizationInvitationService(
        OrganizationInvitationRepository invitationRepository,
        OrganizationRepository organizationRepository,
        UserRepository userRepository,
        Clock clock
    ) {
        return new LookupOrganizationInvitationService(invitationRepository, organizationRepository, userRepository, clock);
    }

    @Bean
    public AcceptOrganizationInvitationService acceptOrganizationInvitationService(
        OrganizationInvitationRepository invitationRepository,
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository membershipRepository,
        UserRepository userRepository,
        EmailVerificationTokenRepository verificationTokenRepository,
        Clock clock
    ) {
        return new AcceptOrganizationInvitationService(
            invitationRepository, organizationRepository, membershipRepository,
            userRepository, verificationTokenRepository, clock
        );
    }

    @Bean
    @Primary
    public AcceptOrganizationInvitationUseCase acceptOrganizationInvitationUseCase(
        AcceptOrganizationInvitationService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalAcceptOrganizationInvitation(service, transactionTemplate);
    }
}
