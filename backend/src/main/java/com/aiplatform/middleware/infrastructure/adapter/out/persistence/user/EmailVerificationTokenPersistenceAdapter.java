package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.time.Instant;
import java.util.Optional;

import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.domain.user.EmailVerificationToken;
import com.aiplatform.middleware.domain.user.UserId;

public class EmailVerificationTokenPersistenceAdapter implements EmailVerificationTokenRepository {

    private final EmailVerificationTokenJpaRepository repository;

    public EmailVerificationTokenPersistenceAdapter(EmailVerificationTokenJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(EmailVerificationToken token) {
        repository.save(new EmailVerificationTokenJpaEntity(
            token.getId(),
            token.getUserId().value(),
            token.getTokenHash(),
            token.getCreatedAt(),
            token.getExpiresAt(),
            token.getUsedAt().orElse(null)
        ));
    }

    @Override
    public Optional<EmailVerificationToken> findByTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(entity -> EmailVerificationToken.reconstitute(
            entity.getId(),
            UserId.from(entity.getUserId()),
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
