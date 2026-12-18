package com.aiplatform.middleware.application.port.out.user;

import java.time.Instant;
import java.util.Optional;

import com.aiplatform.middleware.domain.user.PasswordResetToken;
import com.aiplatform.middleware.domain.user.UserId;

public interface PasswordResetTokenRepository {

    void save(PasswordResetToken token);

    /** Token locked for update until the end of the transaction (double submit). */
    Optional<PasswordResetToken> findByTokenHashForUpdate(String tokenHash);

    /** Creation date of the most recent token issued to the user, used or not. */
    Optional<Instant> findLatestCreatedAtByUserId(UserId userId);

    /** Invalidates the links already sent that have not been used. */
    void deleteUnusedByUserId(UserId userId);
}
