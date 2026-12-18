package com.aiplatform.middleware.infrastructure.adapter.out.email.outbox;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.repository.query.Param;

public interface EmailOutboxJpaRepository extends JpaRepository<EmailOutboxJpaEntity, UUID> {

    /**
     * Locks the oldest due PENDING email. SKIP LOCKED makes concurrent
     * dispatchers (several instances) pick different rows instead of waiting
     * or sending the same email twice. Must run inside a transaction.
     */
    @NativeQuery("""
        SELECT * FROM email_outbox
        WHERE status = 'PENDING' AND next_attempt_at <= :now
        ORDER BY next_attempt_at, created_at
        LIMIT 1
        FOR UPDATE SKIP LOCKED
        """)
    Optional<EmailOutboxJpaEntity> lockNextDue(@Param("now") Instant now);
}
