package com.aiplatform.middleware.application.port.in.user.passwordreset.request;

public interface RequestPasswordResetUseCase {

    /**
     * Sends a password reset link if an active account exists for the email.
     * Behaves the same way whether the account exists or not (no error, no
     * difference in the result), so it cannot be used to find out which
     * emails have an account.
     */
    void execute(RequestPasswordResetCommand command);
}
