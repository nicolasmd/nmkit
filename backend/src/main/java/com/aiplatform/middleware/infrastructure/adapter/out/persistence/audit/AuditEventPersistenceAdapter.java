package com.aiplatform.middleware.infrastructure.adapter.out.persistence.audit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import com.aiplatform.middleware.application.port.out.audit.AuditEventCriteria;
import com.aiplatform.middleware.application.port.out.audit.AuditEventRepository;
import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditEventId;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import com.aiplatform.middleware.domain.user.UserId;

/** Writes and reads the audit log ({@code audit_events}). */
public class AuditEventPersistenceAdapter implements AuditLog, AuditEventRepository {

    private final AuditEventJpaRepository repository;
    private final EntityManager entityManager;

    public AuditEventPersistenceAdapter(AuditEventJpaRepository repository, EntityManager entityManager) {
        this.repository = Objects.requireNonNull(repository);
        this.entityManager = Objects.requireNonNull(entityManager);
    }

    @Override
    public void record(AuditEvent event) {
        // persist, not save: a new immutable row, never a merge
        entityManager.persist(new AuditEventJpaEntity(
            event.id().value(),
            event.occurredAt(),
            event.actorId().map(UserId::value).orElse(null),
            event.action().name(),
            event.targetType().name(),
            event.targetId(),
            new LinkedHashMap<>(event.details())
        ));
    }

    @Override
    public List<AuditEvent> findPage(AuditEventCriteria criteria, int page, int size) {
        // Newest first; id as tie-breaker so pages are stable
        Sort sort = Sort.by(Sort.Order.desc("occurredAt"), Sort.Order.desc("id"));

        return repository.findAll(matching(criteria), PageRequest.of(page, size, sort))
            .stream()
            .map(AuditEventPersistenceAdapter::toDomain)
            .toList();
    }

    @Override
    public long count(AuditEventCriteria criteria) {
        return repository.count(matching(criteria));
    }

    private static Specification<AuditEventJpaEntity> matching(AuditEventCriteria criteria) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            criteria.actorId().ifPresent(actor ->
                predicates.add(builder.equal(root.get("actorId"), actor.value())));
            criteria.targetType().ifPresent(type ->
                predicates.add(builder.equal(root.get("targetType"), type.name())));
            criteria.targetId().ifPresent(id ->
                predicates.add(builder.equal(root.get("targetId"), id)));
            criteria.action().ifPresent(action ->
                predicates.add(builder.equal(root.get("action"), action.name())));
            criteria.from().ifPresent(from ->
                predicates.add(builder.greaterThanOrEqualTo(root.get("occurredAt"), from)));
            criteria.to().ifPresent(to ->
                predicates.add(builder.lessThan(root.get("occurredAt"), to)));
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static AuditEvent toDomain(AuditEventJpaEntity entity) {
        return new AuditEvent(
            AuditEventId.from(entity.getId()),
            entity.getOccurredAt(),
            Optional.ofNullable(entity.getActorId()).map(UserId::from),
            AuditAction.valueOf(entity.getAction()),
            AuditTargetType.valueOf(entity.getTargetType()),
            entity.getTargetId(),
            entity.getDetails() == null ? Map.of() : entity.getDetails()
        );
    }
}
