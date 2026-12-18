package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserJpaRepository
    extends JpaRepository<UserJpaEntity, UUID>, JpaSpecificationExecutor<UserJpaEntity> {

    boolean existsByEmail(String email);

    Optional<UserJpaEntity> findByEmail(String email);

    /** {@code SELECT ... FOR UPDATE}, in id order so concurrent callers lock in the same order. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select u from UserJpaEntity u
        where u.platformRole = :role and u.status = :status
        order by u.id
        """)
    List<UserJpaEntity> findByRoleAndStatusForUpdate(
        @Param("role") String role,
        @Param("status") String status
    );
}
