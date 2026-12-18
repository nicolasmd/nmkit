package com.aiplatform.middleware.application.service.admin;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import java.time.Clock;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailContent;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;
import com.aiplatform.middleware.application.port.in.admin.onboarding.create.CreateOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.create.CreateOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.out.onboarding.HtmlContentSanitizer;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;
import com.aiplatform.middleware.domain.onboarding.OnboardingPlaceholders;

/**
 * Creates a paused onboarding email. The body is cleaned (whitelist) before
 * being stored. Platform administrators only (see {@link PlatformAccessPolicy}).
 */
public class CreateOnboardingEmailService implements CreateOnboardingEmailUseCase {

    private final OnboardingEmailRepository onboardingEmailRepository;
    private final HtmlContentSanitizer sanitizer;
    private final PlatformAccessPolicy platformAccessPolicy;
    private final Clock clock;
    private final AuditLog auditLog;

    public CreateOnboardingEmailService(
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
    public OnboardingEmailView execute(CreateOnboardingEmailCommand command) {
        platformAccessPolicy.requirePlatformAdmin(command.requesterId());

        OnboardingEmailContent content = command.content();
        OnboardingEmail email = OnboardingEmail.create(
            content.name(),
            content.delayDays(),
            content.audience(),
            content.subject(),
            cleanBody(sanitizer, content.bodyHtml()),
            clock.instant()
        );
        onboardingEmailRepository.save(email);
        OnboardingEmailAudit.record(
            auditLog, email.getCreatedAt(), command.requesterId(), AuditAction.ONBOARDING_EMAIL_CREATED, email);

        return OnboardingEmailView.from(email);
    }

    /**
     * Unknown variables are checked on the raw body too: the cleaning would
     * mangle a malformed one (e.g. {@code {{first name}}}) beyond recognition.
     */
    static String cleanBody(HtmlContentSanitizer sanitizer, String rawBody) {
        String body = rawBody == null ? "" : rawBody;
        OnboardingPlaceholders.requireKnown(body, "body");
        return sanitizer.sanitize(body);
    }
}
