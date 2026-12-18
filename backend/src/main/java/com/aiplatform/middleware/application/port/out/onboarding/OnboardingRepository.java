package com.aiplatform.middleware.application.port.out.onboarding;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.domain.user.UserId;

/** Onboarding journal: which onboarding email was handled for which user. */
public interface OnboardingRepository {

    /**
     * Users who may receive the email: active, email verified, not
     * unsubscribed from marketing emails, created in
     * {@code [createdFrom, createdBefore)}, and not yet handled for this email.
     *
     * <p>Keyset pagination on the user id: pass the last id of the previous
     * page as {@code afterUserId} (empty for the first page).
     */
    List<UserId> findDueUserIds(
        OnboardingEmailId emailId,
        Instant createdFrom,
        Instant createdBefore,
        Optional<UserId> afterUserId,
        int limit
    );

    /**
     * Records that the email was handled for the user, unless it already was
     * (possibly by another instance, concurrently).
     *
     * @return {@code false} if it was already recorded: the caller must not send
     */
    boolean recordIfAbsent(UserId userId, OnboardingEmailId emailId, OnboardingEmailOutcome outcome, Instant now);
}
