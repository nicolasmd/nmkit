package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.admin.onboarding.sendtest.SendTestOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.sendtest.SendTestOnboardingEmailUseCase;

public final class TransactionalSendTestOnboardingEmail implements SendTestOnboardingEmailUseCase {

    private final SendTestOnboardingEmailUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalSendTestOnboardingEmail(SendTestOnboardingEmailUseCase delegate, TransactionTemplate transactionTemplate) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void execute(SendTestOnboardingEmailCommand command) {
        transactionTemplate.executeWithoutResult(status -> delegate.execute(command));
    }
}
