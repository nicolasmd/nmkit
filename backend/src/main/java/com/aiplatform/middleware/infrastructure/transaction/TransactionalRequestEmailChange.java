package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.emailchange.request.RequestEmailChangeCommand;
import com.aiplatform.middleware.application.port.in.user.emailchange.request.RequestEmailChangeUseCase;

public final class TransactionalRequestEmailChange implements RequestEmailChangeUseCase {

    private final RequestEmailChangeUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalRequestEmailChange(RequestEmailChangeUseCase delegate, TransactionTemplate transactionTemplate) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void execute(RequestEmailChangeCommand command) {
        transactionTemplate.executeWithoutResult(status -> delegate.execute(command));
    }
}
