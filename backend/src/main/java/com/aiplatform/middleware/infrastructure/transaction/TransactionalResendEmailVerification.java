package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.resendverification.ResendEmailVerificationCommand;
import com.aiplatform.middleware.application.port.in.user.resendverification.ResendEmailVerificationUseCase;

public final class TransactionalResendEmailVerification implements ResendEmailVerificationUseCase {

    private final ResendEmailVerificationUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalResendEmailVerification(
        ResendEmailVerificationUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void execute(ResendEmailVerificationCommand command) {
        transactionTemplate.executeWithoutResult(status -> delegate.execute(command));
    }
}
