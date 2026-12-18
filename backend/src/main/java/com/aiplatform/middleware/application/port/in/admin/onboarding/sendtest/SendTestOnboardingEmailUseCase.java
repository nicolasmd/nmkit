package com.aiplatform.middleware.application.port.in.admin.onboarding.sendtest;

/**
 * Sends an onboarding email right away to the requesting administrator,
 * whatever its status, to preview it. Nothing is recorded in the journal.
 */
public interface SendTestOnboardingEmailUseCase {

    void execute(SendTestOnboardingEmailCommand command);
}
