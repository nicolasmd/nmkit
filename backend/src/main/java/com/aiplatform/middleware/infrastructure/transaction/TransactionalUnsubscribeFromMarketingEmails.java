package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.unsubscribe.UnsubscribeFromMarketingEmailsCommand;
import com.aiplatform.middleware.application.port.in.user.unsubscribe.UnsubscribeFromMarketingEmailsUseCase;

public final class TransactionalUnsubscribeFromMarketingEmails implements UnsubscribeFromMarketingEmailsUseCase {

    private final UnsubscribeFromMarketingEmailsUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalUnsubscribeFromMarketingEmails(
        UnsubscribeFromMarketingEmailsUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void execute(UnsubscribeFromMarketingEmailsCommand command) {
        transactionTemplate.executeWithoutResult(status -> delegate.execute(command));
    }
}
