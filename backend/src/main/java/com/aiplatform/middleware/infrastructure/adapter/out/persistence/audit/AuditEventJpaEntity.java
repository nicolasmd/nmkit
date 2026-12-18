package com.aiplatform.middleware.infrastructure.adapter.out.persistence.audit;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
@Table(name = "audit_events")
public class AuditEventJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(updatable = false)
    private UUID actorId;

    @Column(nullable = false, updatable = false, length = 100)
    private String action;

    @Column(nullable = false, updatable = false, length = 50)
    private String targetType;

    @Column(nullable = false, updatable = false, length = 255)
    private String targetId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false, columnDefinition = "jsonb")
    private Map<String, String> details;

    protected AuditEventJpaEntity() {
    }

    AuditEventJpaEntity(
        UUID id,
        Instant occurredAt,
        UUID actorId,
        String action,
        String targetType,
        String targetId,
        Map<String, String> details
    ) {
        this.id = id;
        this.occurredAt = occurredAt;
        this.actorId = actorId;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.details = details;
    }

    UUID getId() {
        return this.id;
    }

    Instant getOccurredAt() {
        return this.occurredAt;
    }

    UUID getActorId() {
        return this.actorId;
    }

    String getAction() {
        return this.action;
    }

    String getTargetType() {
        return this.targetType;
    }

    String getTargetId() {
        return this.targetId;
    }

    Map<String, String> getDetails() {
        return this.details;
    }
}
