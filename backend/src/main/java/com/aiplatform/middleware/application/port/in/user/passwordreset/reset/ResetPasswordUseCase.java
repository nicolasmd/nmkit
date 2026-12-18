package com.aiplatform.middleware.application.port.in.user.passwordreset.reset;

public interface ResetPasswordUseCase {

    /**
     * Sets a new password with the token of the reset link. The email is
     * verified on the way, the login lock of the email is lifted, and every
     * session opened with the previous password stops working.
     */
    void execute(ResetPasswordCommand command);
}
