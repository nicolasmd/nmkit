package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;
import com.aiplatform.middleware.application.port.in.admin.onboarding.create.CreateOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.create.CreateOnboardingEmailUseCase;

public final class TransactionalCreateOnboardingEmail implements CreateOnboardingEmailUseCase {

    private final CreateOnboardingEmailUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalCreateOnboardingEmail(CreateOnboardingEmailUseCase delegate, TransactionTemplate transactionTemplate) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public OnboardingEmailView execute(CreateOnboardingEmailCommand command) {
        return transactionTemplate.execute(status -> delegate.execute(command));
    }
}
