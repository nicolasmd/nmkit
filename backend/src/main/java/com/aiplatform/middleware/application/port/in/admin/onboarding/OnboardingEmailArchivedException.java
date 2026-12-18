package com.aiplatform.middleware.application.port.in.admin.onboarding;

import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;

/** An archived onboarding email can no longer be edited, activated or paused. */
public class OnboardingEmailArchivedException extends RuntimeException {

    public OnboardingEmailArchivedException(OnboardingEmailId id) {
        super("Onboarding email archived: " + id.value());
    }
}
