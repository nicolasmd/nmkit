package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmailVerificationTokenJpaRepository
    extends JpaRepository<EmailVerificationTokenJpaEntity, UUID> {

    Optional<EmailVerificationTokenJpaEntity> findByTokenHash(String tokenHash);

    @Query("select max(t.createdAt) from EmailVerificationTokenJpaEntity t where t.userId = :userId")
    Optional<Instant> findLatestCreatedAtByUserId(@Param("userId") UUID userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from EmailVerificationTokenJpaEntity t where t.userId = :userId and t.usedAt is null")
    int deleteUnusedByUserId(@Param("userId") UUID userId);

    List<EmailVerificationTokenJpaEntity> findAllByUserId(UUID userId);
}
