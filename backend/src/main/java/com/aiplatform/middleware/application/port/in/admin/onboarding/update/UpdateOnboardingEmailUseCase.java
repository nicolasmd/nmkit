package com.aiplatform.middleware.application.port.in.admin.onboarding.update;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;

/**
 * Edits an onboarding email (platform administrators only). Users who
 * already received it do not get it again.
 */
public interface UpdateOnboardingEmailUseCase {

    OnboardingEmailView execute(UpdateOnboardingEmailCommand command);
}
