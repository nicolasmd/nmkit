package com.aiplatform.middleware.infrastructure.adapter.out.persistence.security;

import java.time.Instant;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoginAttemptJpaRepository extends JpaRepository<LoginAttemptJpaEntity, LoginAttemptJpaId> {

    /** Creates an empty counter unless it exists; never fails on a concurrent insert. */
    @Modifying(flushAutomatically = true)
    @Query(
        value = """
            insert into login_attempts (key_type, key_value, failure_count, updated_at)
            values (:keyType, :keyValue, 0, :now)
            on conflict (key_type, key_value) do nothing
            """,
        nativeQuery = true
    )
    int insertIfAbsent(
        @Param("keyType") String keyType,
        @Param("keyValue") String keyValue,
        @Param("now") Instant now
    );

    /** {@code SELECT ... FOR UPDATE}: the row stays locked until the transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from LoginAttemptJpaEntity a where a.id = :id")
    Optional<LoginAttemptJpaEntity> findByIdForUpdate(@Param("id") LoginAttemptJpaId id);
}
