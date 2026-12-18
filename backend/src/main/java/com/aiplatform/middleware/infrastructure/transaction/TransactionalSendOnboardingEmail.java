package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailResult;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailUseCase;

/** One transaction per user and step: journal entry and outbox row commit together. */
public final class TransactionalSendOnboardingEmail implements SendOnboardingEmailUseCase {

    private final SendOnboardingEmailUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalSendOnboardingEmail(SendOnboardingEmailUseCase delegate, TransactionTemplate transactionTemplate) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public SendOnboardingEmailResult execute(SendOnboardingEmailCommand command) {
        return transactionTemplate.execute(status -> delegate.execute(command));
    }
}
