package com.aiplatform.middleware.application.port.in.admin.onboarding.get;

import java.util.Objects;

import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.domain.user.UserId;

public record GetOnboardingEmailQuery(OnboardingEmailId emailId, UserId requesterId) {

    public GetOnboardingEmailQuery {
        Objects.requireNonNull(emailId, "Onboarding email id is required");
        Objects.requireNonNull(requesterId, "Requester id is required");
    }
}
