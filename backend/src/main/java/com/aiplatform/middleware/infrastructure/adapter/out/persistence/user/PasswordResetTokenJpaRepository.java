package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PasswordResetTokenJpaRepository
    extends JpaRepository<PasswordResetTokenJpaEntity, UUID> {

    /** {@code SELECT ... FOR UPDATE}: the row stays locked until the transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from PasswordResetTokenJpaEntity t where t.tokenHash = :tokenHash")
    Optional<PasswordResetTokenJpaEntity> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Query("select max(t.createdAt) from PasswordResetTokenJpaEntity t where t.userId = :userId")
    Optional<Instant> findLatestCreatedAtByUserId(@Param("userId") UUID userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PasswordResetTokenJpaEntity t where t.userId = :userId and t.usedAt is null")
    int deleteUnusedByUserId(@Param("userId") UUID userId);

    List<PasswordResetTokenJpaEntity> findAllByUserId(UUID userId);
}
