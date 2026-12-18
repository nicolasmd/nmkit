package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.passwordreset.request.RequestPasswordResetCommand;
import com.aiplatform.middleware.application.port.in.user.passwordreset.request.RequestPasswordResetUseCase;

public final class TransactionalRequestPasswordReset implements RequestPasswordResetUseCase {

    private final RequestPasswordResetUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalRequestPasswordReset(RequestPasswordResetUseCase delegate, TransactionTemplate transactionTemplate) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void execute(RequestPasswordResetCommand command) {
        transactionTemplate.executeWithoutResult(status -> delegate.execute(command));
    }
}
