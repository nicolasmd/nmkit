package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.reactivate.ReactivateOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.reactivate.ReactivateOrganizationMemberUseCase;

public final class TransactionalReactivateOrganizationMember implements ReactivateOrganizationMemberUseCase {

    private final ReactivateOrganizationMemberUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalReactivateOrganizationMember(
        ReactivateOrganizationMemberUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationMemberView execute(ReactivateOrganizationMemberCommand command) {
        return transactionTemplate.execute(status -> delegate.execute(command));
    }
}
