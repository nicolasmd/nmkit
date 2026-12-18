package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.update.UpdateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.update.UpdateOrganizationUseCase;

public final class TransactionalUpdateOrganization
    implements UpdateOrganizationUseCase {

    private final UpdateOrganizationUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalUpdateOrganization(
        UpdateOrganizationUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationView execute(UpdateOrganizationCommand command) {
        return transactionTemplate.execute(status ->
            delegate.execute(command)
        );
    }
}
