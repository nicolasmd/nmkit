package com.aiplatform.middleware.infrastructure.transaction;

import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserResult;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

public final class TransactionalCreateUser 
    implements CreateUserUseCase {

    private final CreateUserUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalCreateUser(
        CreateUserUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public CreateUserResult execute(CreateUserCommand command) {
        return transactionTemplate.execute(status ->
            delegate.execute(command)
        );       
    }
}
