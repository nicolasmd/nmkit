package com.aiplatform.middleware.application.service.invitation;

import java.time.Clock;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.OrganizationInvitationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.invitation.revoke.RevokeOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.organization.invitation.revoke.RevokeOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitation;

/**
 * Revokes a pending invitation: its link stops working. Only active
 * administrators with a verified email may do so. Idempotent.
 */
public class RevokeOrganizationInvitationService implements RevokeOrganizationInvitationUseCase {

    private final OrganizationAccessPolicy accessPolicy;
    private final EmailVerificationPolicy emailVerificationPolicy;
    private final OrganizationInvitationRepository invitationRepository;
    private final Clock clock;

    public RevokeOrganizationInvitationService(
        OrganizationAccessPolicy accessPolicy,
        EmailVerificationPolicy emailVerificationPolicy,
        OrganizationInvitationRepository invitationRepository,
        Clock clock
    ) {
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
        this.emailVerificationPolicy = Objects.requireNonNull(emailVerificationPolicy);
        this.invitationRepository = Objects.requireNonNull(invitationRepository);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(RevokeOrganizationInvitationCommand command) {
        emailVerificationPolicy.requireVerified(command.requesterId());
        accessPolicy.requireManageableOrganization(command.organizationId(), command.requesterId());

        // An id from another organization is reported as not found
        OrganizationInvitation invitation = invitationRepository.findById(command.invitationId())
            .filter(found -> found.getOrganizationId().equals(command.organizationId()))
            .orElseThrow(() -> new OrganizationInvitationNotFoundException(
                command.organizationId(), command.invitationId()));

        if (invitation.revoke(clock.instant())) {
            invitationRepository.save(invitation);
        }
    }
}
