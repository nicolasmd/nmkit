package com.aiplatform.middleware.application.port.out.onboarding;

import java.util.List;
import java.util.Optional;

import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;

/** The onboarding emails written by the platform administrators. */
public interface OnboardingEmailRepository {

    void save(OnboardingEmail email);

    Optional<OnboardingEmail> findById(OnboardingEmailId id);

    /** By increasing delay, then name. Archived emails only if asked. */
    List<OnboardingEmail> findAll(boolean includeArchived);

    /** The emails the daily run sends. */
    List<OnboardingEmail> findActive();
}
