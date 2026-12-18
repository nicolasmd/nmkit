package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.emailpreferences.UpdateEmailPreferencesCommand;
import com.aiplatform.middleware.application.port.in.user.emailpreferences.UpdateEmailPreferencesUseCase;

public final class TransactionalUpdateEmailPreferences implements UpdateEmailPreferencesUseCase {

    private final UpdateEmailPreferencesUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalUpdateEmailPreferences(
        UpdateEmailPreferencesUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void execute(UpdateEmailPreferencesCommand command) {
        transactionTemplate.executeWithoutResult(status -> delegate.execute(command));
    }
}
