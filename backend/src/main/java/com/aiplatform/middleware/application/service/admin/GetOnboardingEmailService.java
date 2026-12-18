package com.aiplatform.middleware.application.service.admin;

import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailNotFoundException;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;
import com.aiplatform.middleware.application.port.in.admin.onboarding.get.GetOnboardingEmailQuery;
import com.aiplatform.middleware.application.port.in.admin.onboarding.get.GetOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;

/** Platform administrators only (see {@link PlatformAccessPolicy}). */
public class GetOnboardingEmailService implements GetOnboardingEmailUseCase {

    private final OnboardingEmailRepository onboardingEmailRepository;
    private final PlatformAccessPolicy platformAccessPolicy;

    public GetOnboardingEmailService(
        OnboardingEmailRepository onboardingEmailRepository,
        PlatformAccessPolicy platformAccessPolicy
    ) {
        this.onboardingEmailRepository = Objects.requireNonNull(onboardingEmailRepository);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
    }

    @Override
    public OnboardingEmailView execute(GetOnboardingEmailQuery query) {
        platformAccessPolicy.requirePlatformAdmin(query.requesterId());

        return onboardingEmailRepository.findById(query.emailId())
            .map(OnboardingEmailView::from)
            .orElseThrow(() -> new OnboardingEmailNotFoundException(query.emailId()));
    }
}
