package com.aiplatform.middleware.configuration;

import java.time.Clock;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.admin.audit.list.ListAuditEventsUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.get.GetUserUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.list.ListUsersUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.platformadmin.GrantPlatformAdminUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.platformadmin.RevokePlatformAdminUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.suspend.SuspendUserUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.unsuspend.UnsuspendUserUseCase;
import com.aiplatform.middleware.application.port.out.audit.AuditEventRepository;
import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.service.admin.AdminUserNotifier;
import com.aiplatform.middleware.application.service.admin.AdminUserViews;
import com.aiplatform.middleware.application.service.admin.GetUserService;
import com.aiplatform.middleware.application.service.admin.GrantPlatformAdminService;
import com.aiplatform.middleware.application.service.admin.ListAuditEventsService;
import com.aiplatform.middleware.application.service.admin.ListUsersService;
import com.aiplatform.middleware.application.service.admin.PlatformAdminGuard;
import com.aiplatform.middleware.application.service.admin.RevokePlatformAdminService;
import com.aiplatform.middleware.application.service.admin.SuspendUserService;
import com.aiplatform.middleware.application.service.admin.UnsuspendUserService;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalGrantPlatformAdmin;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalRevokePlatformAdmin;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalSuspendUser;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalUnsuspendUser;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminUseCase;
import com.aiplatform.middleware.application.port.in.admin.organization.get.GetOrganizationDetailsUseCase;
import com.aiplatform.middleware.application.port.in.admin.organization.list.ListOrganizationsUseCase;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.application.service.admin.GetOrganizationDetailsService;
import com.aiplatform.middleware.application.port.in.admin.organization.suspend.SuspendOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.admin.organization.unsuspend.UnsuspendOrganizationUseCase;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.admin.BootstrapPlatformAdminService;
import com.aiplatform.middleware.application.service.admin.ListOrganizationsService;
import com.aiplatform.middleware.application.service.admin.PlatformAccessPolicy;
import com.aiplatform.middleware.application.service.admin.SuspendOrganizationService;
import com.aiplatform.middleware.application.service.admin.UnsuspendOrganizationService;
import com.aiplatform.middleware.infrastructure.adapter.in.bootstrap.PlatformAdminBootstrapRunner;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalBootstrapPlatformAdmin;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalSuspendOrganization;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalUnsuspendOrganization;

/**
 * Platform administration: bootstrap of the first platform admin at startup,
 * organizations (list, suspension), users (list, detail, suspension,
 * platform administrator role) and the audit log.
 */
@Configuration
public class PlatformAdminConfiguration {

    @Bean
    public PlatformAccessPolicy platformAccessPolicy(
        UserRepository userRepository
    ) {
        return new PlatformAccessPolicy(userRepository);
    }

    @Bean
    public BootstrapPlatformAdminService bootstrapPlatformAdminService(
        UserRepository userRepository,
        Clock clock,
        AuditLog auditLog
    ) {
        return new BootstrapPlatformAdminService(userRepository, clock, auditLog);
    }

    @Bean
    @Primary
    public BootstrapPlatformAdminUseCase bootstrapPlatformAdminUseCase(
        BootstrapPlatformAdminService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalBootstrapPlatformAdmin(
            service,
            transactionTemplate
        );
    }

    @Bean
    public PlatformAdminBootstrapRunner platformAdminBootstrapRunner(
        BootstrapPlatformAdminUseCase bootstrapPlatformAdminUseCase,
        @Value("${app.bootstrap.platform-admin-email:}") String platformAdminEmail
    ) {
        return new PlatformAdminBootstrapRunner(
            bootstrapPlatformAdminUseCase,
            platformAdminEmail
        );
    }

    @Bean
    public ListOrganizationsUseCase listOrganizationsUseCase(
        OrganizationRepository organizationRepository,
        PlatformAccessPolicy platformAccessPolicy
    ) {
        return new ListOrganizationsService(organizationRepository, platformAccessPolicy);
    }

    @Bean
    public GetOrganizationDetailsUseCase getOrganizationDetailsUseCase(
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository membershipRepository,
        UserRepository userRepository,
        OrganizationInvitationRepository invitationRepository,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock
    ) {
        return new GetOrganizationDetailsService(
            organizationRepository, membershipRepository, userRepository,
            invitationRepository, platformAccessPolicy, clock);
    }

    @Bean
    public SuspendOrganizationService suspendOrganizationService(
        OrganizationRepository organizationRepository,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock,
        AuditLog auditLog
    ) {
        return new SuspendOrganizationService(organizationRepository, platformAccessPolicy, clock, auditLog);
    }

    @Bean
    @Primary
    public SuspendOrganizationUseCase suspendOrganizationUseCase(
        SuspendOrganizationService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalSuspendOrganization(service, transactionTemplate);
    }

    @Bean
    public UnsuspendOrganizationService unsuspendOrganizationService(
        OrganizationRepository organizationRepository,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock,
        AuditLog auditLog
    ) {
        return new UnsuspendOrganizationService(organizationRepository, platformAccessPolicy, clock, auditLog);
    }

    @Bean
    @Primary
    public UnsuspendOrganizationUseCase unsuspendOrganizationUseCase(
        UnsuspendOrganizationService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalUnsuspendOrganization(service, transactionTemplate);
    }

    // --- Users and platform administrators ---

    @Bean
    public AdminUserViews adminUserViews(
        OrganizationMembershipRepository membershipRepository,
        OrganizationRepository organizationRepository
    ) {
        return new AdminUserViews(membershipRepository, organizationRepository);
    }

    @Bean
    public AdminUserNotifier adminUserNotifier(AuditLog auditLog, EmailOutbox emailOutbox) {
        return new AdminUserNotifier(auditLog, emailOutbox);
    }

    @Bean
    public PlatformAdminGuard platformAdminGuard(
        UserRepository userRepository,
        PlatformAccessPolicy platformAccessPolicy
    ) {
        return new PlatformAdminGuard(userRepository, platformAccessPolicy);
    }

    @Bean
    public ListUsersUseCase listUsersUseCase(
        UserRepository userRepository,
        PlatformAccessPolicy platformAccessPolicy
    ) {
        return new ListUsersService(userRepository, platformAccessPolicy);
    }

    @Bean
    public GetUserUseCase getUserUseCase(
        UserRepository userRepository,
        AdminUserViews adminUserViews,
        PlatformAccessPolicy platformAccessPolicy
    ) {
        return new GetUserService(userRepository, adminUserViews, platformAccessPolicy);
    }

    @Bean
    public SuspendUserService suspendUserService(
        UserRepository userRepository,
        PlatformAdminGuard platformAdminGuard,
        AdminUserNotifier adminUserNotifier,
        AdminUserViews adminUserViews,
        Clock clock
    ) {
        return new SuspendUserService(userRepository, platformAdminGuard, adminUserNotifier, adminUserViews, clock);
    }

    @Bean
    @Primary
    public SuspendUserUseCase suspendUserUseCase(
        SuspendUserService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalSuspendUser(service, transactionTemplate);
    }

    @Bean
    public UnsuspendUserService unsuspendUserService(
        UserRepository userRepository,
        PlatformAccessPolicy platformAccessPolicy,
        AdminUserNotifier adminUserNotifier,
        AdminUserViews adminUserViews,
        Clock clock
    ) {
        return new UnsuspendUserService(userRepository, platformAccessPolicy, adminUserNotifier, adminUserViews, clock);
    }

    @Bean
    @Primary
    public UnsuspendUserUseCase unsuspendUserUseCase(
        UnsuspendUserService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalUnsuspendUser(service, transactionTemplate);
    }

    @Bean
    public GrantPlatformAdminService grantPlatformAdminService(
        UserRepository userRepository,
        PlatformAccessPolicy platformAccessPolicy,
        AdminUserNotifier adminUserNotifier,
        AdminUserViews adminUserViews,
        Clock clock
    ) {
        return new GrantPlatformAdminService(userRepository, platformAccessPolicy, adminUserNotifier, adminUserViews, clock);
    }

    @Bean
    @Primary
    public GrantPlatformAdminUseCase grantPlatformAdminUseCase(
        GrantPlatformAdminService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalGrantPlatformAdmin(service, transactionTemplate);
    }

    @Bean
    public RevokePlatformAdminService revokePlatformAdminService(
        UserRepository userRepository,
        PlatformAdminGuard platformAdminGuard,
        AdminUserNotifier adminUserNotifier,
        AdminUserViews adminUserViews,
        Clock clock
    ) {
        return new RevokePlatformAdminService(userRepository, platformAdminGuard, adminUserNotifier, adminUserViews, clock);
    }

    @Bean
    @Primary
    public RevokePlatformAdminUseCase revokePlatformAdminUseCase(
        RevokePlatformAdminService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalRevokePlatformAdmin(service, transactionTemplate);
    }

    // --- Audit log ---

    @Bean
    public ListAuditEventsUseCase listAuditEventsUseCase(
        AuditEventRepository auditEventRepository,
        UserRepository userRepository,
        PlatformAccessPolicy platformAccessPolicy
    ) {
        return new ListAuditEventsService(auditEventRepository, userRepository, platformAccessPolicy);
    }
}
