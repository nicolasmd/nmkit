package com.aiplatform.middleware.application.port.in.onboarding.sendone;

public enum SendOnboardingEmailResult {
    /** Email queued and recorded in the journal. */
    SENT,
    /** Recorded without email: the user is outside the email's audience. */
    SKIPPED,
    /** Nothing done: the user is gone, inactive, unverified or unsubscribed, or the email is no longer active. */
    NOT_ELIGIBLE,
    /** Nothing done: the email was already handled for this user (earlier run or another instance). */
    ALREADY_HANDLED
}
