package com.aiplatform.middleware.application.port.in.user.emailchange.request;

public interface RequestEmailChangeUseCase {

    /**
     * Sends a confirmation link to the new address. The account keeps its
     * current address until the link is used.
     */
    void execute(RequestEmailChangeCommand command);
}
