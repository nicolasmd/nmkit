package com.aiplatform.middleware.application.port.in.admin.onboarding.list;

import java.util.List;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;

/** Lists the onboarding sequence by increasing delay (platform administrators only). */
public interface ListOnboardingEmailsUseCase {

    List<OnboardingEmailView> execute(ListOnboardingEmailsQuery query);
}
