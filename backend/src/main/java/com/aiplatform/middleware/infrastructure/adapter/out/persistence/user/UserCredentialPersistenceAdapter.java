package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.util.Optional;

import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.domain.user.UserId;

public class UserCredentialPersistenceAdapter implements UserCredentialRepository {

    private final UserCredentialJpaRepository repository;

    public UserCredentialPersistenceAdapter(
        UserCredentialJpaRepository repository
    ) {
        this.repository = repository;
    }

    @Override
    public void save(UserId userId, String passwordHash) {
        UserCredentialJpaEntity entity = new UserCredentialJpaEntity(
            userId.value(),
            passwordHash
        );
        repository.save(entity);
    }

    @Override
    public Optional<String> findPasswordHashByUserId(UserId userId) {
        return repository.findById(userId.value())
            .map(UserCredentialJpaEntity::getPasswordHash);
    }
}
