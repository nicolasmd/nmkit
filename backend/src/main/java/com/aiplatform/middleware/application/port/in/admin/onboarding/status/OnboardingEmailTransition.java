package com.aiplatform.middleware.application.port.in.admin.onboarding.status;

/** Status changes an administrator can ask for. */
public enum OnboardingEmailTransition {
    /** Include the email in the daily run. */
    ACTIVATE,
    /** Stop sending it, keep it editable. */
    PAUSE,
    /** Withdraw it for good (read only afterwards). */
    ARCHIVE
}
