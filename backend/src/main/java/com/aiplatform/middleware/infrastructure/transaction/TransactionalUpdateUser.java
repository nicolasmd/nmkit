package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.update.UpdateUserCommand;
import com.aiplatform.middleware.application.port.in.user.update.UpdateUserResult;
import com.aiplatform.middleware.application.port.in.user.update.UpdateUserUseCase;

public final class TransactionalUpdateUser implements UpdateUserUseCase {

    private final UpdateUserUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalUpdateUser(
        UpdateUserUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public UpdateUserResult execute(UpdateUserCommand command) {
        return transactionTemplate.execute(status ->
            delegate.execute(command)
        );
    }
}
