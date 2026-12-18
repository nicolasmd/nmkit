package com.aiplatform.middleware.infrastructure.transaction;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import com.aiplatform.middleware.application.port.in.user.login.LoginThrottleUseCase;

/**
 * Each counter update runs in its own short transaction (row locks held only
 * for the update). The check is a plain read.
 */
public final class TransactionalLoginThrottle implements LoginThrottleUseCase {

    private final LoginThrottleUseCase delegate;
    private final TransactionTemplate transactionTemplate;

    public TransactionalLoginThrottle(LoginThrottleUseCase delegate, TransactionTemplate transactionTemplate) {
        this.delegate = Objects.requireNonNull(delegate);
        this.transactionTemplate = Objects.requireNonNull(transactionTemplate);
    }

    @Override
    public void ensureAllowed(String email, String ipAddress) {
        delegate.ensureAllowed(email, ipAddress);
    }

    @Override
    public void recordFailure(String email, String ipAddress) {
        transactionTemplate.executeWithoutResult(status -> delegate.recordFailure(email, ipAddress));
    }

    @Override
    public void recordSuccess(String email) {
        transactionTemplate.executeWithoutResult(status -> delegate.recordSuccess(email));
    }
}
