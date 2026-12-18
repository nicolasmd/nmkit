package com.aiplatform.middleware.application.service.admin;

import java.util.List;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;
import com.aiplatform.middleware.application.port.in.admin.onboarding.list.ListOnboardingEmailsQuery;
import com.aiplatform.middleware.application.port.in.admin.onboarding.list.ListOnboardingEmailsUseCase;
import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;

/** Platform administrators only (see {@link PlatformAccessPolicy}). */
public class ListOnboardingEmailsService implements ListOnboardingEmailsUseCase {

    private final OnboardingEmailRepository onboardingEmailRepository;
    private final PlatformAccessPolicy platformAccessPolicy;

    public ListOnboardingEmailsService(
        OnboardingEmailRepository onboardingEmailRepository,
        PlatformAccessPolicy platformAccessPolicy
    ) {
        this.onboardingEmailRepository = Objects.requireNonNull(onboardingEmailRepository);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
    }

    @Override
    public List<OnboardingEmailView> execute(ListOnboardingEmailsQuery query) {
        platformAccessPolicy.requirePlatformAdmin(query.requesterId());

        return onboardingEmailRepository.findAll(query.includeArchived())
            .stream()
            .map(OnboardingEmailView::from)
            .toList();
    }
}
