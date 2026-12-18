package com.aiplatform.middleware.application.port.in.user.resendverification;

/**
 * Sends a new verification email to the current user. Links sent before
 * stop working. Limited to one email per minute.
 */
public interface ResendEmailVerificationUseCase {

    void execute(ResendEmailVerificationCommand command);
}
