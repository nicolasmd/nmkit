package com.aiplatform.middleware.application.port.out.organization;

import java.util.List;
import java.util.Optional;

import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;

public interface OrganizationRepository {

    void save(Organization organization);

    boolean existsById(OrganizationId id);

    Optional<Organization> findById(OrganizationId id);

    /**
     * Locks the organization row until the end of the current transaction
     * ({@code SELECT ... FOR UPDATE}). Serializes concurrent changes that
     * must see each other, such as the "last administrator" check.
     * Must be called inside a transaction; does nothing if the
     * organization does not exist.
     */
    void lockById(OrganizationId id);

    List<Organization> findAllByIds(List<OrganizationId> organizationIds);

    /**
     * One page of every organization, newest first.
     *
     * @param page zero-based page index
     * @param size page size
     */
    List<Organization> findPage(int page, int size);

    long count();
}