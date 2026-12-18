package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.verifyemail.VerifyEmailCommand;
import com.aiplatform.middleware.application.port.in.user.verifyemail.VerifyEmailUseCase;

public final class TransactionalVerifyEmail implements VerifyEmailUseCase {

    private final VerifyEmailUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalVerifyEmail(VerifyEmailUseCase delegate, TransactionTemplate transactionTemplate) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void execute(VerifyEmailCommand command) {
        transactionTemplate.executeWithoutResult(status -> delegate.execute(command));
    }
}
