package com.aiplatform.middleware.infrastructure.adapter.out.persistence.onboarding;

import java.util.List;
import java.util.Optional;

import com.aiplatform.middleware.application.port.out.onboarding.OnboardingEmailRepository;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmail;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailStatus;

public class OnboardingEmailPersistenceAdapter implements OnboardingEmailRepository {

    private final OnboardingEmailJpaRepository repository;

    public OnboardingEmailPersistenceAdapter(OnboardingEmailJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void save(OnboardingEmail email) {
        repository.save(new OnboardingEmailJpaEntity(
            email.getId().value(),
            email.getName(),
            email.getDelayDays(),
            email.getAudience(),
            email.getSubject(),
            email.getBodyHtml(),
            email.getStatus(),
            email.getCreatedAt(),
            email.getUpdatedAt()
        ));
    }

    @Override
    public Optional<OnboardingEmail> findById(OnboardingEmailId id) {
        return repository.findById(id.value()).map(OnboardingEmailPersistenceAdapter::toDomain);
    }

    @Override
    public List<OnboardingEmail> findAll(boolean includeArchived) {
        List<OnboardingEmailJpaEntity> entities = includeArchived
            ? repository.findAllByOrderByDelayDaysAscNameAscIdAsc()
            : repository.findByStatusNotOrderByDelayDaysAscNameAscIdAsc(OnboardingEmailStatus.ARCHIVED);
        return entities.stream().map(OnboardingEmailPersistenceAdapter::toDomain).toList();
    }

    @Override
    public List<OnboardingEmail> findActive() {
        return repository.findByStatusOrderByDelayDaysAscNameAscIdAsc(OnboardingEmailStatus.ACTIVE)
            .stream()
            .map(OnboardingEmailPersistenceAdapter::toDomain)
            .toList();
    }

    private static OnboardingEmail toDomain(OnboardingEmailJpaEntity entity) {
        return OnboardingEmail.reconstitute(
            OnboardingEmailId.from(entity.getId()),
            entity.getName(),
            entity.getDelayDays(),
            entity.getAudience(),
            entity.getSubject(),
            entity.getBodyHtml(),
            entity.getStatus(),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}
