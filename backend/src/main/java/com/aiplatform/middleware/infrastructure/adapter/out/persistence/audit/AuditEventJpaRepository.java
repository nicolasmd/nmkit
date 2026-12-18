package com.aiplatform.middleware.infrastructure.adapter.out.persistence.audit;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface AuditEventJpaRepository
    extends JpaRepository<AuditEventJpaEntity, UUID>, JpaSpecificationExecutor<AuditEventJpaEntity> {
}
