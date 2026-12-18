package com.aiplatform.middleware.application.port.out.user;

import java.time.Instant;
import java.util.Optional;

import com.aiplatform.middleware.domain.user.EmailChangeRequest;
import com.aiplatform.middleware.domain.user.UserId;

public interface EmailChangeRequestRepository {

    void save(EmailChangeRequest request);

    /** Request locked for update until the end of the transaction (double submit). */
    Optional<EmailChangeRequest> findByTokenHashForUpdate(String tokenHash);

    /** Creation date of the most recent request of the user, used or not. */
    Optional<Instant> findLatestCreatedAtByUserId(UserId userId);

    /** Invalidates the confirmation links already sent that have not been used. */
    void deleteUnusedByUserId(UserId userId);
}
