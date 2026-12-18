package com.aiplatform.middleware.application.port.in.admin.onboarding.status;

import java.util.Objects;

import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.domain.user.UserId;

public record ChangeOnboardingEmailStatusCommand(
    OnboardingEmailId emailId,
    UserId requesterId,
    OnboardingEmailTransition transition
) {

    public ChangeOnboardingEmailStatusCommand {
        Objects.requireNonNull(emailId, "Onboarding email id is required");
        Objects.requireNonNull(requesterId, "Requester id is required");
        Objects.requireNonNull(transition, "Transition is required");
    }
}
