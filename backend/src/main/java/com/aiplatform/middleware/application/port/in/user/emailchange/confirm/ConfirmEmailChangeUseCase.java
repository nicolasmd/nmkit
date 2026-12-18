package com.aiplatform.middleware.application.port.in.user.emailchange.confirm;

public interface ConfirmEmailChangeUseCase {

    /**
     * Replaces the address of the account with the one the link was sent to.
     * The new address is verified, the previous one is notified, and every
     * session of the user stops working (they log in with the new address).
     */
    void execute(ConfirmEmailChangeCommand command);
}
