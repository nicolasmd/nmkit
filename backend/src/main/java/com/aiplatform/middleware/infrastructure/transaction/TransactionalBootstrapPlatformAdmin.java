package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminCommand;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminResult;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminUseCase;

public final class TransactionalBootstrapPlatformAdmin implements BootstrapPlatformAdminUseCase {

    private final BootstrapPlatformAdminUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalBootstrapPlatformAdmin(
        BootstrapPlatformAdminUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public BootstrapPlatformAdminResult execute(BootstrapPlatformAdminCommand command) {
        return transactionTemplate.execute(status ->
            delegate.execute(command)
        );
    }
}
