package com.aiplatform.middleware.application.service.admin;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailArchivedException;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailNotFoundException;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;
import com.aiplatform.middleware.application.port.in.admin.onboarding.status.ChangeOnboardingEmailStatusCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.status.ChangeOnboardingEmailStatusUseCase;
import com.aiplatform.middleware.application.port.in.admin.onboarding.status.OnboardingEmailTransition;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;

/**
 * Activates, pauses or archives an onboarding email. Archiving an archived
 * email changes nothing; any other change of an archived email is refused.
 * Platform administrators only (see {@link PlatformAccessPolicy}).
 */
public class ChangeOnboardingEmailStatusService implements ChangeOnboardingEmailStatusUseCase {

    private final OnboardingEmailRepository onboardingEmailRepository;
    private final PlatformAccessPolicy platformAccessPolicy;
    private final Clock clock;
    private final AuditLog auditLog;

    public ChangeOnboardingEmailStatusService(
        OnboardingEmailRepository onboardingEmailRepository,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock,
        AuditLog auditLog
    ) {
        this.onboardingEmailRepository = Objects.requireNonNull(onboardingEmailRepository);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
        this.clock = Objects.requireNonNull(clock);
        this.auditLog = Objects.requireNonNull(auditLog);
    }

    @Override
    public OnboardingEmailView execute(ChangeOnboardingEmailStatusCommand command) {
        platformAccessPolicy.requirePlatformAdmin(command.requesterId());

        OnboardingEmail email = onboardingEmailRepository.findById(command.emailId())
            .orElseThrow(() -> new OnboardingEmailNotFoundException(command.emailId()));
        if (email.isArchived() && command.transition() != OnboardingEmailTransition.ARCHIVE) {
            throw new OnboardingEmailArchivedException(email.getId());
        }

        Instant now = clock.instant();
        boolean changed = switch (command.transition()) {
            case ACTIVATE -> email.activate(now);
            case PAUSE -> email.pause(now);
            case ARCHIVE -> email.archive(now);
        };
        if (changed) {
            onboardingEmailRepository.save(email);
            AuditAction action = switch (command.transition()) {
                case ACTIVATE -> AuditAction.ONBOARDING_EMAIL_ACTIVATED;
                case PAUSE -> AuditAction.ONBOARDING_EMAIL_PAUSED;
                case ARCHIVE -> AuditAction.ONBOARDING_EMAIL_ARCHIVED;
            };
            OnboardingEmailAudit.record(auditLog, now, command.requesterId(), action, email);
        }

        return OnboardingEmailView.from(email);
    }
}
