package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.deactivate.DeactivateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.deactivate.DeactivateOrganizationUseCase;

public final class TransactionalDeactivateOrganization
    implements DeactivateOrganizationUseCase {

    private final DeactivateOrganizationUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalDeactivateOrganization(
        DeactivateOrganizationUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationView execute(DeactivateOrganizationCommand command) {
        return transactionTemplate.execute(status ->
            delegate.execute(command)
        );
    }
}
