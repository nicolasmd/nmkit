package com.aiplatform.middleware.application.port.out.security;

import java.time.Instant;
import java.util.Optional;

import com.aiplatform.middleware.domain.security.LoginAttemptCounter;
import com.aiplatform.middleware.domain.security.LoginAttemptKeyType;

public interface LoginAttemptRepository {

    /** Current counter, read without lock (check before a login attempt). */
    Optional<LoginAttemptCounter> find(LoginAttemptKeyType keyType, String key);

    /**
     * Counter locked for update until the end of the transaction, created
     * empty if it does not exist yet: concurrent failures for the same key
     * are counted one after the other.
     */
    LoginAttemptCounter lockOrCreate(LoginAttemptKeyType keyType, String key, Instant now);

    void save(LoginAttemptCounter counter);
}
