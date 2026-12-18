package com.aiplatform.middleware.application.port.in.admin.onboarding.list;

import java.util.Objects;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param requesterId     platform administrator
 * @param includeArchived whether archived emails are listed too
 */
public record ListOnboardingEmailsQuery(UserId requesterId, boolean includeArchived) {

    public ListOnboardingEmailsQuery {
        Objects.requireNonNull(requesterId, "Requester id is required");
    }
}
