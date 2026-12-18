package com.aiplatform.middleware.configuration;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.application.port.in.admin.onboarding.create.CreateOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.in.admin.onboarding.get.GetOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.in.admin.onboarding.list.ListOnboardingEmailsUseCase;
import com.aiplatform.middleware.application.port.in.admin.onboarding.sendtest.SendTestOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.in.admin.onboarding.status.ChangeOnboardingEmailStatusUseCase;
import com.aiplatform.middleware.application.port.in.admin.onboarding.update.UpdateOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.in.onboarding.send.SendOnboardingEmailsUseCase;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.onboarding.HtmlContentSanitizer;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingRepository;
import com.aiplatform.middleware.application.port.out.user.UnsubscribeTokenSigner;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.admin.ChangeOnboardingEmailStatusService;
import com.aiplatform.middleware.application.service.admin.CreateOnboardingEmailService;
import com.aiplatform.middleware.application.service.admin.GetOnboardingEmailService;
import com.aiplatform.middleware.application.service.admin.ListOnboardingEmailsService;
import com.aiplatform.middleware.application.service.admin.PlatformAccessPolicy;
import com.aiplatform.middleware.application.service.admin.SendTestOnboardingEmailService;
import com.aiplatform.middleware.application.service.admin.UpdateOnboardingEmailService;
import com.aiplatform.middleware.application.service.onboarding.OnboardingEmailMessages;
import com.aiplatform.middleware.application.service.onboarding.SendOnboardingEmailService;
import com.aiplatform.middleware.application.service.onboarding.SendOnboardingEmailsService;
import com.aiplatform.middleware.infrastructure.adapter.in.scheduler.OnboardingEmailScheduler;
import com.aiplatform.middleware.infrastructure.adapter.out.security.HmacUnsubscribeTokenSigner;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalChangeOnboardingEmailStatus;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalCreateOnboardingEmail;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalSendOnboardingEmail;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalSendTestOnboardingEmail;
import com.aiplatform.middleware.infrastructure.transaction.TransactionalUpdateOnboardingEmail;

/**
 * Onboarding email sequence, stored in the database and managed by platform
 * administrators: the daily run, the administration use cases, and the
 * marketing unsubscribe token. Writes get a {@code @Primary} transactional
 * wrapper; reads run without a transaction.
 */
@Configuration
public class OnboardingConfiguration {

    @Bean
    public UnsubscribeTokenSigner unsubscribeTokenSigner(
        @Value("${app.email.unsubscribe-secret}") String secret
    ) {
        return new HmacUnsubscribeTokenSigner(secret);
    }

    @Bean
    public OnboardingEmailMessages onboardingEmailMessages(UnsubscribeTokenSigner unsubscribeTokenSigner) {
        return new OnboardingEmailMessages(unsubscribeTokenSigner);
    }

    // ---------- Daily run ----------

    @Bean
    public SendOnboardingEmailService sendOnboardingEmailService(
        UserRepository userRepository,
        OrganizationMembershipRepository organizationMembershipRepository,
        OnboardingEmailRepository onboardingEmailRepository,
        OnboardingRepository onboardingRepository,
        OnboardingEmailMessages onboardingEmailMessages,
        EmailOutbox emailOutbox,
        Clock clock
    ) {
        return new SendOnboardingEmailService(
            userRepository,
            organizationMembershipRepository,
            onboardingEmailRepository,
            onboardingRepository,
            onboardingEmailMessages,
            emailOutbox,
            clock
        );
    }

    @Bean
    @Primary
    public SendOnboardingEmailUseCase sendOnboardingEmailUseCase(
        SendOnboardingEmailService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalSendOnboardingEmail(service, transactionTemplate);
    }

    /** No transaction of its own: each user is handled in a transaction by the use case above. */
    @Bean
    public SendOnboardingEmailsUseCase sendOnboardingEmailsUseCase(
        OnboardingEmailRepository onboardingEmailRepository,
        OnboardingRepository onboardingRepository,
        SendOnboardingEmailUseCase sendOnboardingEmailUseCase,
        Clock clock,
        @Value("${app.onboarding.zone:Europe/Paris}") ZoneId zone,
        @Value("${app.onboarding.page-size:100}") int pageSize
    ) {
        return new SendOnboardingEmailsService(
            onboardingEmailRepository,
            onboardingRepository,
            sendOnboardingEmailUseCase,
            clock,
            zone,
            pageSize
        );
    }

    @Bean
    @ConditionalOnProperty(name = "app.onboarding.scheduler.enabled", havingValue = "true", matchIfMissing = true)
    public OnboardingEmailScheduler onboardingEmailScheduler(SendOnboardingEmailsUseCase sendOnboardingEmailsUseCase) {
        return new OnboardingEmailScheduler(sendOnboardingEmailsUseCase);
    }

    // ---------- Administration ----------

    @Bean
    public ListOnboardingEmailsUseCase listOnboardingEmailsUseCase(
        OnboardingEmailRepository onboardingEmailRepository,
        PlatformAccessPolicy platformAccessPolicy
    ) {
        return new ListOnboardingEmailsService(onboardingEmailRepository, platformAccessPolicy);
    }

    @Bean
    public GetOnboardingEmailUseCase getOnboardingEmailUseCase(
        OnboardingEmailRepository onboardingEmailRepository,
        PlatformAccessPolicy platformAccessPolicy
    ) {
        return new GetOnboardingEmailService(onboardingEmailRepository, platformAccessPolicy);
    }

    @Bean
    public CreateOnboardingEmailService createOnboardingEmailService(
        OnboardingEmailRepository onboardingEmailRepository,
        HtmlContentSanitizer htmlContentSanitizer,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock,
        AuditLog auditLog
    ) {
        return new CreateOnboardingEmailService(onboardingEmailRepository, htmlContentSanitizer, platformAccessPolicy, clock, auditLog);
    }

    @Bean
    @Primary
    public CreateOnboardingEmailUseCase createOnboardingEmailUseCase(
        CreateOnboardingEmailService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalCreateOnboardingEmail(service, transactionTemplate);
    }

    @Bean
    public UpdateOnboardingEmailService updateOnboardingEmailService(
        OnboardingEmailRepository onboardingEmailRepository,
        HtmlContentSanitizer htmlContentSanitizer,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock,
        AuditLog auditLog
    ) {
        return new UpdateOnboardingEmailService(onboardingEmailRepository, htmlContentSanitizer, platformAccessPolicy, clock, auditLog);
    }

    @Bean
    @Primary
    public UpdateOnboardingEmailUseCase updateOnboardingEmailUseCase(
        UpdateOnboardingEmailService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalUpdateOnboardingEmail(service, transactionTemplate);
    }

    @Bean
    public ChangeOnboardingEmailStatusService changeOnboardingEmailStatusService(
        OnboardingEmailRepository onboardingEmailRepository,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock,
        AuditLog auditLog
    ) {
        return new ChangeOnboardingEmailStatusService(onboardingEmailRepository, platformAccessPolicy, clock, auditLog);
    }

    @Bean
    @Primary
    public ChangeOnboardingEmailStatusUseCase changeOnboardingEmailStatusUseCase(
        ChangeOnboardingEmailStatusService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalChangeOnboardingEmailStatus(service, transactionTemplate);
    }

    @Bean
    public SendTestOnboardingEmailService sendTestOnboardingEmailService(
        OnboardingEmailRepository onboardingEmailRepository,
        OnboardingEmailMessages onboardingEmailMessages,
        EmailOutbox emailOutbox,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock,
        AuditLog auditLog
    ) {
        return new SendTestOnboardingEmailService(
            onboardingEmailRepository, onboardingEmailMessages, emailOutbox, platformAccessPolicy, clock, auditLog
        );
    }

    @Bean
    @Primary
    public SendTestOnboardingEmailUseCase sendTestOnboardingEmailUseCase(
        SendTestOnboardingEmailService service,
        TransactionTemplate transactionTemplate
    ) {
        return new TransactionalSendTestOnboardingEmail(service, transactionTemplate);
    }
}
