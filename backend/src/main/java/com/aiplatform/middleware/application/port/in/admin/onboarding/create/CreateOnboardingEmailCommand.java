package com.aiplatform.middleware.application.port.in.admin.onboarding.create;

import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailContent;
import com.aiplatform.middleware.domain.user.UserId;

public record CreateOnboardingEmailCommand(UserId requesterId, OnboardingEmailContent content) {

    public CreateOnboardingEmailCommand {
        Objects.requireNonNull(requesterId, "Requester id is required");
        Objects.requireNonNull(content, "Content is required");
    }
}
