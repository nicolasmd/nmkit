package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.invitation.revoke.RevokeOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.organization.invitation.revoke.RevokeOrganizationInvitationUseCase;

public final class TransactionalRevokeOrganizationInvitation implements RevokeOrganizationInvitationUseCase {

    private final RevokeOrganizationInvitationUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalRevokeOrganizationInvitation(
        RevokeOrganizationInvitationUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void execute(RevokeOrganizationInvitationCommand command) {
        transactionTemplate.executeWithoutResult(status -> delegate.execute(command));
    }
}
