package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.passwordreset.reset.ResetPasswordCommand;
import com.aiplatform.middleware.application.port.in.user.passwordreset.reset.ResetPasswordUseCase;

public final class TransactionalResetPassword implements ResetPasswordUseCase {

    private final ResetPasswordUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalResetPassword(ResetPasswordUseCase delegate, TransactionTemplate transactionTemplate) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void execute(ResetPasswordCommand command) {
        transactionTemplate.executeWithoutResult(status -> delegate.execute(command));
    }
}
