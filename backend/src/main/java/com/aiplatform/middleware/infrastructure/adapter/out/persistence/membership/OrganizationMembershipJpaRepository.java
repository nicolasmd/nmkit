package com.aiplatform.middleware.infrastructure.adapter.out.persistence.membership;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationMembershipJpaRepository
    extends JpaRepository<OrganizationMembershipJpaEntity, OrganizationMembershipJpaId> {

    List<OrganizationMembershipJpaEntity> findByIdUserId(UUID userId);

    long countByIdOrganizationIdAndStatus(UUID organizationId, String status);

    long countByIdOrganizationIdAndStatusAndRole(UUID organizationId, String status, String role);

    List<OrganizationMembershipJpaEntity> findByIdOrganizationIdOrderByCreatedAtAscIdUserIdAsc(UUID organizationId);
}