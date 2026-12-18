package com.aiplatform.middleware.application.port.in.user.unsubscribe;

/**
 * Opt-out from the link of a marketing email, without logging in.
 * Idempotent: an already unsubscribed user (or a deleted account) gets no error.
 */
public interface UnsubscribeFromMarketingEmailsUseCase {

    void execute(UnsubscribeFromMarketingEmailsCommand command);
}
