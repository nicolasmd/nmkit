package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.admin.organization.unsuspend.UnsuspendOrganizationCommand;
import com.aiplatform.middleware.application.port.in.admin.organization.unsuspend.UnsuspendOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;

public final class TransactionalUnsuspendOrganization implements UnsuspendOrganizationUseCase {

    private final UnsuspendOrganizationUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalUnsuspendOrganization(
        UnsuspendOrganizationUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationView execute(UnsuspendOrganizationCommand command) {
        return transactionTemplate.execute(status ->
            delegate.execute(command)
        );
    }
}
