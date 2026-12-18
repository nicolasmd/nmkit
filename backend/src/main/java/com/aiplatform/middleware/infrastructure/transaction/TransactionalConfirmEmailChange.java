package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.emailchange.confirm.ConfirmEmailChangeCommand;
import com.aiplatform.middleware.application.port.in.user.emailchange.confirm.ConfirmEmailChangeUseCase;

public final class TransactionalConfirmEmailChange implements ConfirmEmailChangeUseCase {

    private final ConfirmEmailChangeUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalConfirmEmailChange(ConfirmEmailChangeUseCase delegate, TransactionTemplate transactionTemplate) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void execute(ConfirmEmailChangeCommand command) {
        transactionTemplate.executeWithoutResult(status -> delegate.execute(command));
    }
}
