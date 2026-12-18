package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;
import com.aiplatform.middleware.application.port.in.admin.onboarding.update.UpdateOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.update.UpdateOnboardingEmailUseCase;

public final class TransactionalUpdateOnboardingEmail implements UpdateOnboardingEmailUseCase {

    private final UpdateOnboardingEmailUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalUpdateOnboardingEmail(UpdateOnboardingEmailUseCase delegate, TransactionTemplate transactionTemplate) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OnboardingEmailView execute(UpdateOnboardingEmailCommand command) {
        return transactionTemplate.execute(status -> delegate.execute(command));
    }
}
