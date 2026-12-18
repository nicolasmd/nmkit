package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.invitation.OrganizationInvitationView;
import com.aiplatform.middleware.application.port.in.organization.invitation.create.CreateOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.organization.invitation.create.CreateOrganizationInvitationUseCase;

public final class TransactionalCreateOrganizationInvitation implements CreateOrganizationInvitationUseCase {

    private final CreateOrganizationInvitationUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalCreateOrganizationInvitation(
        CreateOrganizationInvitationUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationInvitationView execute(CreateOrganizationInvitationCommand command) {
        return transactionTemplate.execute(status -> delegate.execute(command));
    }
}
