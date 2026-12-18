package com.aiplatform.middleware.domain.onboarding;

import java.util.Objects;
import java.util.UUID;

public record OnboardingEmailId(UUID value) {

    public OnboardingEmailId {
        Objects.requireNonNull(value, "Onboarding email id is required");
    }

    public static OnboardingEmailId generate() {
        return new OnboardingEmailId(UUID.randomUUID());
    }

    public static OnboardingEmailId from(UUID value) {
        return new OnboardingEmailId(value);
    }
}
