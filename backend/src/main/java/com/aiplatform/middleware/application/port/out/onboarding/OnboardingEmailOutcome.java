package com.aiplatform.middleware.application.port.out.onboarding;

/** What was done for a user and a given onboarding email. */
public enum OnboardingEmailOutcome {
    /** The email was queued in the outbox. */
    SENT,
    /** The user was outside the email's audience on the day it was due. */
    SKIPPED
}
