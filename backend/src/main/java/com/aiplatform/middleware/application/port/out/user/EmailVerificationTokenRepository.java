package com.aiplatform.middleware.application.port.out.user;

import java.time.Instant;
import java.util.Optional;

import com.aiplatform.middleware.domain.user.EmailVerificationToken;
import com.aiplatform.middleware.domain.user.UserId;

public interface EmailVerificationTokenRepository {

    void save(EmailVerificationToken token);

    Optional<EmailVerificationToken> findByTokenHash(String tokenHash);

    /** Creation date of the most recent token issued to the user, used or not. */
    Optional<Instant> findLatestCreatedAtByUserId(UserId userId);

    /** Invalidates the links already sent that have not been used. */
    void deleteUnusedByUserId(UserId userId);
}
