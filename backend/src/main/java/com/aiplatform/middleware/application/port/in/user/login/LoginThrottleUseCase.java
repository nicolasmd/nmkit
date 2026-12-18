package com.aiplatform.middleware.application.port.in.user.login;

import com.aiplatform.middleware.application.port.in.user.TooManyLoginAttemptsException;

/**
 * Limits failed logins, per email typed and per client IP address.
 * The login itself (password check, session) is done by the caller.
 */
public interface LoginThrottleUseCase {

    /**
     * To call before checking the password: while locked, even the right
     * password is refused.
     *
     * @throws TooManyLoginAttemptsException if the email or the IP address is locked
     */
    void ensureAllowed(String email, String ipAddress);

    /** Wrong password (or unknown email): counts a failure for the email and the IP address. */
    void recordFailure(String email, String ipAddress);

    /** Successful login: forgets the failures of the email (not those of the IP address). */
    void recordSuccess(String email);
}
