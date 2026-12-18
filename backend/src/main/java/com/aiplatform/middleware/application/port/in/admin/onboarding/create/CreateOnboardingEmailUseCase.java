package com.aiplatform.middleware.application.port.in.admin.onboarding.create;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;

/**
 * Adds an email to the onboarding sequence (platform administrators only).
 * It starts paused: nobody receives it until it is activated.
 */
public interface CreateOnboardingEmailUseCase {

    OnboardingEmailView execute(CreateOnboardingEmailCommand command);
}
