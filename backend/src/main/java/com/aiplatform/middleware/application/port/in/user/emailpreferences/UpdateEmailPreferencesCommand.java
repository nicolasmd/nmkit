package com.aiplatform.middleware.application.port.in.user.emailpreferences;

import java.util.Objects;

import com.aiplatform.middleware.domain.user.UserId;

/** @param marketingEmails true to receive marketing emails (onboarding...), false to opt out */
public record UpdateEmailPreferencesCommand(UserId userId, boolean marketingEmails) {

    public UpdateEmailPreferencesCommand {
        Objects.requireNonNull(userId, "User id is required");
    }
}
