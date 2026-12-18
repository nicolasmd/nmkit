package com.aiplatform.middleware.application.service.admin;

import java.time.Clock;
import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailNotFoundException;
import com.aiplatform.middleware.application.port.in.admin.onboarding.sendtest.SendTestOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.sendtest.SendTestOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.application.service.onboarding.OnboardingEmailMessages;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;
import com.aiplatform.middleware.domain.user.User;

/**
 * Queues an onboarding email for the requesting administrator, with their
 * own first name and unsubscribe link, exactly as a user would get it.
 * Platform administrators only (see {@link PlatformAccessPolicy}).
 */
public class SendTestOnboardingEmailService implements SendTestOnboardingEmailUseCase {

    private final OnboardingEmailRepository onboardingEmailRepository;
    private final OnboardingEmailMessages messages;
    private final EmailOutbox emailOutbox;
    private final PlatformAccessPolicy platformAccessPolicy;
    private final Clock clock;
    private final AuditLog auditLog;

    public SendTestOnboardingEmailService(
        OnboardingEmailRepository onboardingEmailRepository,
        OnboardingEmailMessages messages,
        EmailOutbox emailOutbox,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock,
        AuditLog auditLog
    ) {
        this.onboardingEmailRepository = Objects.requireNonNull(onboardingEmailRepository);
        this.messages = Objects.requireNonNull(messages);
        this.emailOutbox = Objects.requireNonNull(emailOutbox);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
        this.clock = Objects.requireNonNull(clock);
        this.auditLog = Objects.requireNonNull(auditLog);
    }

    @Override
    public void execute(SendTestOnboardingEmailCommand command) {
        User administrator = platformAccessPolicy.requirePlatformAdmin(command.requesterId());

        OnboardingEmail email = onboardingEmailRepository.findById(command.emailId())
            .orElseThrow(() -> new OnboardingEmailNotFoundException(command.emailId()));

        emailOutbox.enqueue(messages.to(administrator, email));
        OnboardingEmailAudit.record(
            auditLog, clock.instant(), administrator.getId(), AuditAction.ONBOARDING_EMAIL_TEST_SENT, email);
    }
}
