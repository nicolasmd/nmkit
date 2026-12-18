package com.aiplatform.middleware.application.port.in.admin.onboarding.sendtest;

import java.util.Objects;

import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param emailId     email to preview
 * @param requesterId platform administrator, who receives the test
 */
public record SendTestOnboardingEmailCommand(OnboardingEmailId emailId, UserId requesterId) {

    public SendTestOnboardingEmailCommand {
        Objects.requireNonNull(emailId, "Onboarding email id is required");
        Objects.requireNonNull(requesterId, "Requester id is required");
    }
}
