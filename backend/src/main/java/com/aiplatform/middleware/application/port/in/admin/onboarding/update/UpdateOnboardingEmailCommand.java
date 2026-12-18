package com.aiplatform.middleware.application.port.in.admin.onboarding.update;

import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailContent;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.domain.user.UserId;

public record UpdateOnboardingEmailCommand(OnboardingEmailId emailId, UserId requesterId, OnboardingEmailContent content) {

    public UpdateOnboardingEmailCommand {
        Objects.requireNonNull(emailId, "Onboarding email id is required");
        Objects.requireNonNull(requesterId, "Requester id is required");
        Objects.requireNonNull(content, "Content is required");
    }
}
