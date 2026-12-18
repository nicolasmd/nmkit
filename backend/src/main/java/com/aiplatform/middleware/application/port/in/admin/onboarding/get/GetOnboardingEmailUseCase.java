package com.aiplatform.middleware.application.port.in.admin.onboarding.get;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;

/** Reads one onboarding email (platform administrators only). */
public interface GetOnboardingEmailUseCase {

    OnboardingEmailView execute(GetOnboardingEmailQuery query);
}
