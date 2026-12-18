package com.aiplatform.middleware.application.port.in.user.verifyemail;

/**
 * Confirms a user's email address with the token received by email.
 * Idempotent: a token of an already verified user is accepted.
 */
public interface VerifyEmailUseCase {

    void execute(VerifyEmailCommand command);
}
