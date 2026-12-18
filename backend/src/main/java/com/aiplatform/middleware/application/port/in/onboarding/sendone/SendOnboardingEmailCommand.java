package com.aiplatform.middleware.application.port.in.onboarding.sendone;

import java.util.Objects;

import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.domain.user.UserId;

public record SendOnboardingEmailCommand(UserId userId, OnboardingEmailId emailId) {

    public SendOnboardingEmailCommand {
        Objects.requireNonNull(userId, "User id is required");
        Objects.requireNonNull(emailId, "Onboarding email id is required");
    }
}
