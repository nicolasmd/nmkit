package com.aiplatform.middleware.application.port.out.invitation;

import java.util.List;
import java.util.Optional;

import com.aiplatform.middleware.domain.invitation.OrganizationInvitation;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitationId;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.Email;

public interface OrganizationInvitationRepository {

    /** Inserts or updates; written immediately (see the adapter). */
    void save(OrganizationInvitation invitation);

    Optional<OrganizationInvitation> findById(OrganizationInvitationId id);

    Optional<OrganizationInvitation> findByTokenHash(String tokenHash);

    /**
     * Same as {@link #findByTokenHash}, and locks the invitation until the end
     * of the current transaction, so it cannot be accepted twice at once.
     */
    Optional<OrganizationInvitation> findByTokenHashForUpdate(String tokenHash);

    /** The pending invitation of this email to the organization, expired or not. */
    Optional<OrganizationInvitation> findPendingByOrganizationIdAndEmail(OrganizationId organizationId, Email email);

    /** Pending invitations of the organization, expired or not, newest first. */
    List<OrganizationInvitation> findPendingByOrganizationId(OrganizationId organizationId);
}
