package com.aiplatform.middleware.application.port.in.admin.onboarding;

import java.time.Instant;
import java.util.UUID;

import com.aiplatform.middleware.domain.onboarding.OnboardingAudience;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailStatus;

/** An onboarding email as shown to platform administrators ({@code bodyHtml}: as stored, i.e. cleaned). */
public record OnboardingEmailView(
    UUID id,
    String name,
    int delayDays,
    OnboardingAudience audience,
    String subject,
    String bodyHtml,
    OnboardingEmailStatus status,
    Instant createdAt,
    Instant updatedAt
) {

    public static OnboardingEmailView from(OnboardingEmail email) {
        return new OnboardingEmailView(
            email.getId().value(),
            email.getName(),
            email.getDelayDays(),
            email.getAudience(),
            email.getSubject(),
            email.getBodyHtml(),
            email.getStatus(),
            email.getCreatedAt(),
            email.getUpdatedAt()
        );
    }
}
