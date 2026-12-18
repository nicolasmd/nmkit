package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.invitation.accept.AcceptOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.organization.invitation.accept.AcceptOrganizationInvitationUseCase;

public final class TransactionalAcceptOrganizationInvitation implements AcceptOrganizationInvitationUseCase {

    private final AcceptOrganizationInvitationUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalAcceptOrganizationInvitation(
        AcceptOrganizationInvitationUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationMemberView execute(AcceptOrganizationInvitationCommand command) {
        return transactionTemplate.execute(status -> delegate.execute(command));
    }
}
