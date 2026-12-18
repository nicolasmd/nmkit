package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;
import com.aiplatform.middleware.application.port.in.admin.onboarding.status.ChangeOnboardingEmailStatusCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.status.ChangeOnboardingEmailStatusUseCase;

public final class TransactionalChangeOnboardingEmailStatus implements ChangeOnboardingEmailStatusUseCase {

    private final ChangeOnboardingEmailStatusUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalChangeOnboardingEmailStatus(ChangeOnboardingEmailStatusUseCase delegate, TransactionTemplate transactionTemplate) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OnboardingEmailView execute(ChangeOnboardingEmailStatusCommand command) {
        return transactionTemplate.execute(status -> delegate.execute(command));
    }
}
