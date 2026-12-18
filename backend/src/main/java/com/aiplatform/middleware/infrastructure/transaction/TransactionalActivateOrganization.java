package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.activate.ActivateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.activate.ActivateOrganizationUseCase;

public final class TransactionalActivateOrganization
    implements ActivateOrganizationUseCase {

    private final ActivateOrganizationUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalActivateOrganization(
        ActivateOrganizationUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationView execute(ActivateOrganizationCommand command) {
        return transactionTemplate.execute(status ->
            delegate.execute(command)
        );
    }
}
