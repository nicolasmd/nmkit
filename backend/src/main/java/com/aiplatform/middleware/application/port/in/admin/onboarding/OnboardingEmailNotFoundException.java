package com.aiplatform.middleware.application.port.in.admin.onboarding;

import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;

/** Thrown when a use case targets an onboarding email that does not exist. */
public class OnboardingEmailNotFoundException extends RuntimeException {

    public OnboardingEmailNotFoundException(OnboardingEmailId id) {
        super("Onboarding email not found: " + id.value());
    }
}
