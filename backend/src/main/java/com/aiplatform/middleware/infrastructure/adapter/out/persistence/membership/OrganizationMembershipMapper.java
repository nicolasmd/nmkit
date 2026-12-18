package com.aiplatform.middleware.infrastructure.adapter.out.persistence.membership;

import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

public final class OrganizationMembershipMapper {

    public OrganizationMembershipJpaEntity toEntity(
        OrganizationMembership membership
    ) {
        return new OrganizationMembershipJpaEntity(
            new OrganizationMembershipJpaId(
                membership.getOrganizationId().value(),
                membership.getUserId().value()
            ),
            membership.getRole().name(),
            membership.getStatus().name(),
            membership.getCreatedAt(),
            membership.getUpdatedAt()
        );
    }

    public OrganizationMembership toDomain(
        OrganizationMembershipJpaEntity entity
    ) {
        return OrganizationMembership.reconstitute(
            OrganizationId.from(entity.getId().getOrganizationId()),
            UserId.from(entity.getId().getUserId()),
            OrganizationRole.valueOf(entity.getRole()),
            MembershipStatus.valueOf(entity.getStatus()),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}