package com.aiplatform.middleware.infrastructure.adapter.out.persistence.membership;

import java.util.List;
import java.util.Optional;

import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

public class OrganizationMembershipPersistenceAdapter 
    implements OrganizationMembershipRepository {

    private OrganizationMembershipJpaRepository repository;

    private OrganizationMembershipMapper mapper;

    public OrganizationMembershipPersistenceAdapter(
        OrganizationMembershipJpaRepository repository,
        OrganizationMembershipMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public boolean existsByOrganizationIdAndUserId(OrganizationId organizationId, UserId userId) {
        OrganizationMembershipJpaId organizationMembershipJpaId = new OrganizationMembershipJpaId(
            organizationId.value(),
            userId.value()
        );

        return repository.existsById(organizationMembershipJpaId);
    }

    @Override
    public Optional<OrganizationMembership> findByOrganizationIdAndUserId(
        OrganizationId organizationId,
        UserId userId
    ) {
        return repository
            .findById(new OrganizationMembershipJpaId(organizationId.value(), userId.value()))
            .map(mapper::toDomain);
    }

    @Override
    public long countActiveMembers(OrganizationId organizationId) {
        return repository.countByIdOrganizationIdAndStatus(
            organizationId.value(),
            MembershipStatus.ACTIVE.name()
        );
    }

    @Override
    public long countActiveAdministrators(OrganizationId organizationId) {
        return repository.countByIdOrganizationIdAndStatusAndRole(
            organizationId.value(),
            MembershipStatus.ACTIVE.name(),
            OrganizationRole.ADMIN.name()
        );
    }

    @Override
    public List<OrganizationMembership> findByOrganizationId(OrganizationId organizationId) {
        return repository
            .findByIdOrganizationIdOrderByCreatedAtAscIdUserIdAsc(organizationId.value())
            .stream()
            .map(mapper::toDomain)
            .toList();
    }

    @Override
    public void save(OrganizationMembership membership) {
        OrganizationMembershipJpaEntity jpaMembership = mapper.toEntity(membership);
        
        repository.save(jpaMembership);
    }

    @Override
    public List<OrganizationMembership> findByUserId(UserId userId) {
        return repository
            .findByIdUserId(userId.value())
            .stream()
            .map(mapper::toDomain)
            .toList();
    }
    
}
