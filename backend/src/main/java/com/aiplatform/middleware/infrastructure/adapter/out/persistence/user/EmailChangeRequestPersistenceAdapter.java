package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.time.Instant;
import java.util.Optional;

import com.aiplatform.middleware.application.port.out.user.EmailChangeRequestRepository;
import com.aiplatform.middleware.domain.user.EmailChangeRequest;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;

public class EmailChangeRequestPersistenceAdapter implements EmailChangeRequestRepository {

    private final EmailChangeRequestJpaRepository repository;

    public EmailChangeRequestPersistenceAdapter(EmailChangeRequestJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(EmailChangeRequest request) {
        repository.save(new EmailChangeRequestJpaEntity(
            request.getId(),
            request.getUserId().value(),
            request.getNewEmail().value(),
            request.getTokenHash(),
            request.getCreatedAt(),
            request.getExpiresAt(),
            request.getUsedAt().orElse(null)
        ));
    }

    @Override
    public Optional<EmailChangeRequest> findByTokenHashForUpdate(String tokenHash) {
        return repository.findByTokenHashForUpdate(tokenHash).map(entity -> EmailChangeRequest.reconstitute(
            entity.getId(),
            UserId.from(entity.getUserId()),
            new Email(entity.getNewEmail()),
            entity.getTokenHash(),
            entity.getCreatedAt(),
            entity.getExpiresAt(),
            entity.getUsedAt()
        ));
    }

    @Override
    public Optional<Instant> findLatestCreatedAtByUserId(UserId userId) {
        return repository.findLatestCreatedAtByUserId(userId.value());
    }

    @Override
    public void deleteUnusedByUserId(UserId userId) {
        repository.deleteUnusedByUserId(userId.value());
    }
}
