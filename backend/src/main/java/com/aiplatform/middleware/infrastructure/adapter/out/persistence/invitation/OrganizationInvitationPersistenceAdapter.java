package com.aiplatform.middleware.infrastructure.adapter.out.persistence.invitation;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.invitation.InvitationStatus;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitation;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitationId;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;

public class OrganizationInvitationPersistenceAdapter implements OrganizationInvitationRepository {

    private final OrganizationInvitationJpaRepository repository;

    public OrganizationInvitationPersistenceAdapter(OrganizationInvitationJpaRepository repository) {
        this.repository = repository;
    }

    /**
     * Flushed at once: on flush, Hibernate runs inserts before updates, so
     * revoking the previous pending invitation and inserting the new one in
     * the same flush would break the "one pending invitation" unique index.
     */
    @Override
    public void save(OrganizationInvitation invitation) {
        repository.saveAndFlush(new OrganizationInvitationJpaEntity(
            invitation.getId().value(),
            invitation.getOrganizationId().value(),
            invitation.getEmail().value(),
            invitation.getRole().name(),
            invitation.getTokenHash(),
            invitation.getInvitedBy().value(),
            invitation.getStatus().name(),
            invitation.getAcceptedBy().map(UserId::value).orElse(null),
            invitation.getCreatedAt(),
            invitation.getExpiresAt(),
            invitation.getUpdatedAt()
        ));
    }

    @Override
    public Optional<OrganizationInvitation> findById(OrganizationInvitationId id) {
        return repository.findById(id.value()).map(OrganizationInvitationPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<OrganizationInvitation> findByTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(OrganizationInvitationPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<OrganizationInvitation> findByTokenHashForUpdate(String tokenHash) {
        return repository.findByTokenHashForUpdate(tokenHash).map(OrganizationInvitationPersistenceAdapter::toDomain);
    }

    @Override
    public Optional<OrganizationInvitation> findPendingByOrganizationIdAndEmail(
        OrganizationId organizationId,
        Email email
    ) {
        return repository
            .findByOrganizationIdAndEmailAndStatus(
                organizationId.value(), email.value(), InvitationStatus.PENDING.name())
            .map(OrganizationInvitationPersistenceAdapter::toDomain);
    }

    @Override
    public List<OrganizationInvitation> findPendingByOrganizationId(OrganizationId organizationId) {
        return repository
            .findByOrganizationIdAndStatusOrderByCreatedAtDescIdAsc(
                organizationId.value(), InvitationStatus.PENDING.name())
            .stream()
            .map(OrganizationInvitationPersistenceAdapter::toDomain)
            .toList();
    }

    private static OrganizationInvitation toDomain(OrganizationInvitationJpaEntity entity) {
        UUID acceptedBy = entity.getAcceptedBy();
        return OrganizationInvitation.reconstitute(
            OrganizationInvitationId.from(entity.getId()),
            OrganizationId.from(entity.getOrganizationId()),
            new Email(entity.getEmail()),
            OrganizationRole.valueOf(entity.getRole()),
            entity.getTokenHash(),
            UserId.from(entity.getInvitedBy()),
            InvitationStatus.valueOf(entity.getStatus()),
            acceptedBy == null ? null : UserId.from(acceptedBy),
            entity.getCreatedAt(),
            entity.getExpiresAt(),
            entity.getUpdatedAt()
        );
    }
}
