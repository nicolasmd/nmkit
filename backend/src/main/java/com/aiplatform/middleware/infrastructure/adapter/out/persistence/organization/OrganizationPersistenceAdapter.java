package com.aiplatform.middleware.infrastructure.adapter.out.persistence.organization;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;

public class OrganizationPersistenceAdapter implements OrganizationRepository {

    private final OrganizationJpaRepository repository;
    private final OrganizationMapper mapper;

    public OrganizationPersistenceAdapter(
        OrganizationJpaRepository repository,
        OrganizationMapper mapper
    ) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public void save(Organization organization) {
        OrganizationJpaEntity entity = mapper.toEntity(organization);
        repository.save(entity);
    }

    @Override
    public boolean existsById(OrganizationId id) {
        return repository.existsById(id.value());
    }

    @Override
    public Optional<Organization> findById(OrganizationId id) {
        return repository.findById(id.value())
            .map(mapper::toDomain);
    }

    @Override
    public void lockById(OrganizationId id) {
        repository.findByIdForUpdate(id.value());
    }

    @Override
    public List<Organization> findAllByIds(List<OrganizationId> organizationIds) {
        if (organizationIds.isEmpty()) {
            return List.of();
        }

        List<UUID> ids = organizationIds.stream()
            .map(OrganizationId::value)
            .toList();

        // One "WHERE id IN (...)" query instead of one query per organization
        return repository.findAllById(ids)
            .stream()
            .map(mapper::toDomain)
            .toList();
    }

    @Override
    public List<Organization> findPage(int page, int size) {
        // Newest first; id as tie-breaker so pages are stable
        Sort sort = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));

        return repository.findAll(PageRequest.of(page, size, sort))
            .stream()
            .map(mapper::toDomain)
            .toList();
    }

    @Override
    public long count() {
        return repository.count();
    }
}
