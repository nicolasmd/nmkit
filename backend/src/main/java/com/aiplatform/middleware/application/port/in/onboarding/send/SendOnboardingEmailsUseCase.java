package com.aiplatform.middleware.application.port.in.onboarding.send;

/**
 * Daily run of the onboarding sequence: queues every onboarding email that is
 * due today. Idempotent: running it twice the same day sends nothing more.
 */
public interface SendOnboardingEmailsUseCase {

    SendOnboardingEmailsResult execute();
}
