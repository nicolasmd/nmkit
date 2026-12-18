package com.aiplatform.middleware.domain.onboarding;

/**
 * Lifecycle of an onboarding email. An email is never deleted: the journal
 * keeps track of who received it.
 */
public enum OnboardingEmailStatus {
    /** Part of the sequence: sent by the daily run. */
    ACTIVE,
    /** Kept aside: not sent, can be edited and activated again. */
    PAUSED,
    /** Withdrawn for good: not sent, read only. */
    ARCHIVED
}
