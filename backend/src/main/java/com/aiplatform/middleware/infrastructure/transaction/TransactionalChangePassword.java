package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.changepassword.ChangePasswordCommand;
import com.aiplatform.middleware.application.port.in.user.changepassword.ChangePasswordUseCase;

public final class TransactionalChangePassword implements ChangePasswordUseCase {

    private final ChangePasswordUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalChangePassword(
        ChangePasswordUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void execute(ChangePasswordCommand command) {
        transactionTemplate.executeWithoutResult(status ->
            delegate.execute(command)
        );
    }
}
