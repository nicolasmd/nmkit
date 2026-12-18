package com.aiplatform.middleware.application.port.in.onboarding.send;

/**
 * @param sent    emails queued
 * @param skipped users outside the email's audience (recorded, nothing sent)
 * @param failed  users whose email raised an error: nothing recorded, retried on the next run
 */
public record SendOnboardingEmailsResult(int sent, int skipped, int failed) {
}
