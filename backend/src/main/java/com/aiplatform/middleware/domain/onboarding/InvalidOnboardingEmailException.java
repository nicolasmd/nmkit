package com.aiplatform.middleware.domain.onboarding;

/** An onboarding email breaks one of its rules (length, delay, unknown variable...). */
public class InvalidOnboardingEmailException extends RuntimeException {

    public InvalidOnboardingEmailException(String message) {
        super(message);
    }
}
