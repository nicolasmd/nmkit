package com.aiplatform.middleware.infrastructure.adapter.out.persistence.security;

import java.time.Instant;
import java.util.Optional;

import com.aiplatform.middleware.application.port.out.security.LoginAttemptRepository;
import com.aiplatform.middleware.domain.security.LoginAttemptCounter;
import com.aiplatform.middleware.domain.security.LoginAttemptKeyType;

public class LoginAttemptPersistenceAdapter implements LoginAttemptRepository {

    private final LoginAttemptJpaRepository repository;

    public LoginAttemptPersistenceAdapter(LoginAttemptJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<LoginAttemptCounter> find(LoginAttemptKeyType keyType, String key) {
        return repository.findById(new LoginAttemptJpaId(keyType.name(), key))
            .map(LoginAttemptPersistenceAdapter::toDomain);
    }

    @Override
    public LoginAttemptCounter lockOrCreate(LoginAttemptKeyType keyType, String key, Instant now) {
        // Insert first, then lock: SELECT ... FOR UPDATE cannot lock a row that does not exist yet
        repository.insertIfAbsent(keyType.name(), key, now);

        return repository.findByIdForUpdate(new LoginAttemptJpaId(keyType.name(), key))
            .map(LoginAttemptPersistenceAdapter::toDomain)
            .orElseThrow(() -> new IllegalStateException("Login attempt counter not found after insert"));
    }

    @Override
    public void save(LoginAttemptCounter counter) {
        repository.save(new LoginAttemptJpaEntity(
            new LoginAttemptJpaId(counter.getKeyType().name(), counter.getKey()),
            counter.getFailureCount(),
            counter.getWindowStartedAt().orElse(null),
            counter.getLockedUntil().orElse(null),
            counter.getUpdatedAt()
        ));
    }

    private static LoginAttemptCounter toDomain(LoginAttemptJpaEntity entity) {
        return LoginAttemptCounter.reconstitute(
            LoginAttemptKeyType.valueOf(entity.getId().getKeyType()),
            entity.getId().getKeyValue(),
            entity.getFailureCount(),
            entity.getWindowStartedAt(),
            entity.getLockedUntil(),
            entity.getUpdatedAt()
        );
    }
}
