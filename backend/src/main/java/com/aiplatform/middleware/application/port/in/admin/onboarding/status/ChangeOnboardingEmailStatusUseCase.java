package com.aiplatform.middleware.application.port.in.admin.onboarding.status;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;

/**
 * Activates, pauses or archives an onboarding email (platform administrators
 * only). Asking for the current status changes nothing; an archived email
 * cannot change any more.
 */
public interface ChangeOnboardingEmailStatusUseCase {

    OnboardingEmailView execute(ChangeOnboardingEmailStatusCommand command);
}
