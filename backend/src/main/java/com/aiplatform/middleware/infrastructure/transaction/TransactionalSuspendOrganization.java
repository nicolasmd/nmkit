package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.admin.organization.suspend.SuspendOrganizationCommand;
import com.aiplatform.middleware.application.port.in.admin.organization.suspend.SuspendOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;

public final class TransactionalSuspendOrganization implements SuspendOrganizationUseCase {

    private final SuspendOrganizationUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalSuspendOrganization(
        SuspendOrganizationUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationView execute(SuspendOrganizationCommand command) {
        return transactionTemplate.execute(status ->
            delegate.execute(command)
        );
    }
}
