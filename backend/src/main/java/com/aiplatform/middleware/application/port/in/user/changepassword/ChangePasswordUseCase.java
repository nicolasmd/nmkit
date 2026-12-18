package com.aiplatform.middleware.application.port.in.user.changepassword;

public interface ChangePasswordUseCase {

    /**
     * Changes the password of the user. Returns nothing: the caller only
     * needs to know it succeeded (an exception is thrown otherwise).
     */
    void execute(ChangePasswordCommand command);
}
