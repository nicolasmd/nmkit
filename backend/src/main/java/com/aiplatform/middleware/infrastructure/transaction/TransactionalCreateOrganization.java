package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;

public final class TransactionalCreateOrganization
    implements CreateOrganizationUseCase {

    private final CreateOrganizationUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalCreateOrganization(
        CreateOrganizationUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationView execute(
        CreateOrganizationCommand command
    ) {
        return transactionTemplate.execute(status ->
            delegate.execute(command)
        );
    }
}
