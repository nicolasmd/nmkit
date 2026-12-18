package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.changerole.ChangeOrganizationMemberRoleCommand;
import com.aiplatform.middleware.application.port.in.organization.member.changerole.ChangeOrganizationMemberRoleUseCase;

public final class TransactionalChangeOrganizationMemberRole implements ChangeOrganizationMemberRoleUseCase {

    private final ChangeOrganizationMemberRoleUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalChangeOrganizationMemberRole(
        ChangeOrganizationMemberRoleUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationMemberView execute(ChangeOrganizationMemberRoleCommand command) {
        return transactionTemplate.execute(status -> delegate.execute(command));
    }
}
