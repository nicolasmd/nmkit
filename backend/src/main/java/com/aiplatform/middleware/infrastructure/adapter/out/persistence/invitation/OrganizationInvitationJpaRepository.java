package com.aiplatform.middleware.infrastructure.adapter.out.persistence.invitation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrganizationInvitationJpaRepository
    extends JpaRepository<OrganizationInvitationJpaEntity, UUID> {

    Optional<OrganizationInvitationJpaEntity> findByTokenHash(String tokenHash);

    /** {@code SELECT ... FOR UPDATE}: the row stays locked until the transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from OrganizationInvitationJpaEntity i where i.tokenHash = :tokenHash")
    Optional<OrganizationInvitationJpaEntity> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    Optional<OrganizationInvitationJpaEntity> findByOrganizationIdAndEmailAndStatus(
        UUID organizationId, String email, String status);

    List<OrganizationInvitationJpaEntity> findByOrganizationIdAndStatusOrderByCreatedAtDescIdAsc(
        UUID organizationId, String status);
}
