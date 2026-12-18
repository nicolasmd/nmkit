package com.aiplatform.middleware.application.port.in.onboarding.sendone;

/**
 * Handles one onboarding email for one user, in its own transaction: re-checks
 * eligibility on fresh data, records the journal entry and queues the email
 * together.
 * Called by {@code SendOnboardingEmailsUseCase} for each due user.
 */
public interface SendOnboardingEmailUseCase {

    SendOnboardingEmailResult execute(SendOnboardingEmailCommand command);
}
