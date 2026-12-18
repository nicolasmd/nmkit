package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;
import com.aiplatform.middleware.application.port.in.admin.user.unsuspend.UnsuspendUserUseCase;

public final class TransactionalUnsuspendUser implements UnsuspendUserUseCase {

    private final UnsuspendUserUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalUnsuspendUser(
        UnsuspendUserUseCase delegate,
        TransactionTemplate transactionTemplate
    ) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public UserDetailView execute(AdminUserCommand command) {
        return transactionTemplate.execute(status ->
            delegate.execute(command)
        );
    }
}
