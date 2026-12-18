package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.suspend.SuspendOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.suspend.SuspendOrganizationMemberUseCase;

public final class TransactionalSuspendOrganizationMember implements SuspendOrganizationMemberUseCase {

    private final SuspendOrganizationMemberUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalSuspendOrganizationMember(
        SuspendOrganizationMemberUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OrganizationMemberView execute(SuspendOrganizationMemberCommand command) {
        return transactionTemplate.execute(status -> delegate.execute(command));
    }
}
