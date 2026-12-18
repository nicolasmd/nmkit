package com.aiplatform.middleware.application.port.in.admin.onboarding;

import com.aiplatform.middleware.domain.onboarding.OnboardingAudience;

/**
 * Editable fields of an onboarding email, as written by the administrator.
 * Validated by the domain ({@code OnboardingEmail}); {@code bodyHtml} is
 * cleaned before being stored.
 */
public record OnboardingEmailContent(
    String name,
    int delayDays,
    OnboardingAudience audience,
    String subject,
    String bodyHtml
) {
}
