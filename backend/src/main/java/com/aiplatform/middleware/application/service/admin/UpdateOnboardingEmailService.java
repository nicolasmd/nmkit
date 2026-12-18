package com.aiplatform.middleware.application.service.admin;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import java.time.Clock;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailArchivedException;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailContent;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailNotFoundException;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;
import com.aiplatform.middleware.application.port.in.admin.onboarding.update.UpdateOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.update.UpdateOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.out.onboarding.HtmlContentSanitizer;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;

/**
 * Edits an onboarding email; nothing is written if nothing changed.
 * Platform administrators only (see {@link PlatformAccessPolicy}).
 */
public class UpdateOnboardingEmailService implements UpdateOnboardingEmailUseCase {

    private final OnboardingEmailRepository onboardingEmailRepository;
    private final HtmlContentSanitizer sanitizer;
    private final PlatformAccessPolicy platformAccessPolicy;
    private final Clock clock;
    private final AuditLog auditLog;

    public UpdateOnboardingEmailService(
        OnboardingEmailRepository onboardingEmailRepository,
        HtmlContentSanitizer sanitizer,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock,
        AuditLog auditLog
    ) {
        this.onboardingEmailRepository = Objects.requireNonNull(onboardingEmailRepository);
        this.sanitizer = Objects.requireNonNull(sanitizer);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
        this.clock = Objects.requireNonNull(clock);
        this.auditLog = Objects.requireNonNull(auditLog);
    }

    @Override
    public OnboardingEmailView execute(UpdateOnboardingEmailCommand command) {
        platformAccessPolicy.requirePlatformAdmin(command.requesterId());

        OnboardingEmail email = onboardingEmailRepository.findById(command.emailId())
            .orElseThrow(() -> new OnboardingEmailNotFoundException(command.emailId()));
        if (email.isArchived()) {
            throw new OnboardingEmailArchivedException(email.getId());
        }

        OnboardingEmailContent content = command.content();
        boolean changed = email.update(
            content.name(),
            content.delayDays(),
            content.audience(),
            content.subject(),
            CreateOnboardingEmailService.cleanBody(sanitizer, content.bodyHtml()),
            clock.instant()
        );
        if (changed) {
            onboardingEmailRepository.save(email);
            OnboardingEmailAudit.record(
                auditLog, email.getUpdatedAt(), command.requesterId(), AuditAction.ONBOARDING_EMAIL_UPDATED, email);
        }

        return OnboardingEmailView.from(email);
    }
}
