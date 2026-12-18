package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberUseCase;

public final class TransactionalAddOrganizationMember
    implements AddOrganizationMemberUseCase {

    private final AddOrganizationMemberUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalAddOrganizationMember(
        AddOrganizationMemberUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationMemberView execute(
        AddOrganizationMemberCommand command
    ) {
        return transactionTemplate.execute(status ->
            delegate.execute(command)
        );
    }
}
