package com.aiplatform.middleware.infrastructure.adapter.out.persistence.organization;

import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;

public final class OrganizationMapper {

    public OrganizationJpaEntity toEntity(
        Organization organization
    ) {
        return new OrganizationJpaEntity(
            organization.getId().value(),
            organization.getName(),
            organization.getStatus().name(),
            organization.getCreatedAt(),
            organization.getUpdatedAt()
        );
    }

    public Organization toDomain(
        OrganizationJpaEntity entity
    ) {
        return Organization.reconstitute(
            OrganizationId.from(entity.getId()),
            entity.getName(),
            OrganizationStatus.valueOf(entity.getStatus()),
            entity.getCreatedAt(),
            entity.getUpdatedAt()
        );
    }
}
