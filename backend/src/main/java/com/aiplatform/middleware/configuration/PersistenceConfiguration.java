package com.aiplatform.middleware.configuration;

import javax.sql.DataSource;

import jakarta.persistence.EntityManager;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

import com.aiplatform.middleware.infrastructure.adapter.out.persistence.audit.AuditEventJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.audit.AuditEventPersistenceAdapter;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.invitation.OrganizationInvitationJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.invitation.OrganizationInvitationPersistenceAdapter;

import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.onboarding.OnboardingEmailJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.onboarding.OnboardingEmailPersistenceAdapter;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.onboarding.OnboardingPersistenceAdapter;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.membership.OrganizationMembershipJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.membership.OrganizationMembershipMapper;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.membership.OrganizationMembershipPersistenceAdapter;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.organization.OrganizationJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.organization.OrganizationMapper;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.organization.OrganizationPersistenceAdapter;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.EmailVerificationTokenJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.EmailVerificationTokenPersistenceAdapter;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.UserCredentialJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.UserCredentialPersistenceAdapter;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.UserJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.UserMapper;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.UserPersistenceAdapter;

import com.aiplatform.middleware.application.port.out.security.LoginAttemptRepository;
import com.aiplatform.middleware.application.port.out.user.EmailChangeRequestRepository;
import com.aiplatform.middleware.application.port.out.user.PasswordResetTokenRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.security.LoginAttemptJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.security.LoginAttemptPersistenceAdapter;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.EmailChangeRequestJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.EmailChangeRequestPersistenceAdapter;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.PasswordResetTokenJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.PasswordResetTokenPersistenceAdapter;

@Configuration
public class PersistenceConfiguration {

    /** One adapter for both ports: writing (AuditLog) and reading (AuditEventRepository). */
    @Bean
    public AuditEventPersistenceAdapter auditEventPersistenceAdapter(
        AuditEventJpaRepository repository,
        EntityManager entityManager
    ) {
        return new AuditEventPersistenceAdapter(repository, entityManager);
    }

    @Bean
    public OrganizationMapper organizationMapper() {
        return new OrganizationMapper();
    }

    @Bean
    public OrganizationRepository organizationRepository(
        OrganizationJpaRepository repository,
        OrganizationMapper mapper
    ) {
        return new OrganizationPersistenceAdapter(repository, mapper);
    }

    @Bean
    public UserMapper userMapper() {
        return new UserMapper();
    }

    @Bean
    public UserRepository userRepository(
        UserJpaRepository repository,
        UserMapper mapper
    ) {
        return new UserPersistenceAdapter(repository, mapper);
    }

    @Bean
    public UserCredentialRepository userCredentialRepository(
        UserCredentialJpaRepository repository
    ) {
        return new UserCredentialPersistenceAdapter(repository);
    }

    @Bean
    public EmailVerificationTokenRepository emailVerificationTokenRepository(
        EmailVerificationTokenJpaRepository repository
    ) {
        return new EmailVerificationTokenPersistenceAdapter(repository);
    }

    @Bean
    public PasswordResetTokenRepository passwordResetTokenRepository(
        PasswordResetTokenJpaRepository repository
    ) {
        return new PasswordResetTokenPersistenceAdapter(repository);
    }

    @Bean
    public EmailChangeRequestRepository emailChangeRequestRepository(
        EmailChangeRequestJpaRepository repository
    ) {
        return new EmailChangeRequestPersistenceAdapter(repository);
    }

    @Bean
    public LoginAttemptRepository loginAttemptRepository(
        LoginAttemptJpaRepository repository
    ) {
        return new LoginAttemptPersistenceAdapter(repository);
    }

    @Bean
    public OrganizationMembershipMapper organizationMembershipMapper() {
        return new OrganizationMembershipMapper();
    }

    @Bean
    public OrganizationMembershipRepository organizationMembershipRepository(
        OrganizationMembershipJpaRepository repository,
        OrganizationMembershipMapper mapper
    ) {
        return new OrganizationMembershipPersistenceAdapter(repository, mapper);
    }

    @Bean
    public OrganizationInvitationRepository organizationInvitationRepository(
        OrganizationInvitationJpaRepository repository
    ) {
        return new OrganizationInvitationPersistenceAdapter(repository);
    }

    @Bean
    public OnboardingRepository onboardingRepository(DataSource dataSource) {
        return new OnboardingPersistenceAdapter(JdbcClient.create(dataSource));
    }

    @Bean
    public OnboardingEmailRepository onboardingEmailRepository(OnboardingEmailJpaRepository repository) {
        return new OnboardingEmailPersistenceAdapter(repository);
    }
}
