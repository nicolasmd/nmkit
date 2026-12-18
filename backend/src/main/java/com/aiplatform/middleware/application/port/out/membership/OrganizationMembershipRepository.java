package com.aiplatform.middleware.application.port.out.membership;

import java.util.List;
import java.util.Optional;

import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

public interface OrganizationMembershipRepository {
    
    boolean existsByOrganizationIdAndUserId(
        OrganizationId organizationId,
        UserId userId
    );

    Optional<OrganizationMembership> findByOrganizationIdAndUserId(
        OrganizationId organizationId,
        UserId userId
    );

    List<OrganizationMembership> findByUserId(
        UserId userId
    );

    /**
     * Every membership of the organization, active or suspended, oldest
     * first (user id as tie-breaker, so the order is stable).
     */
    List<OrganizationMembership> findByOrganizationId(OrganizationId organizationId);

    /** Number of ACTIVE memberships with the ADMIN role. */
    long countActiveAdministrators(OrganizationId organizationId);

    /** Number of ACTIVE memberships of the organization. */
    long countActiveMembers(OrganizationId organizationId);

    void save(OrganizationMembership membership);
}
