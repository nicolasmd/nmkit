package com.aiplatform.middleware.application.service.invitation;

import java.time.Clock;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.InvalidOrganizationInvitationException;
import com.aiplatform.middleware.application.port.in.organization.InvalidOrganizationInvitationException.Reason;
import com.aiplatform.middleware.application.port.in.organization.invitation.lookup.LookupOrganizationInvitationQuery;
import com.aiplatform.middleware.application.port.in.organization.invitation.lookup.LookupOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.in.organization.invitation.lookup.OrganizationInvitationDetails;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitation;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.User;

/**
 * Describes an invitation to whoever holds its link, logged in or not, so the
 * front end can show "X invites you to join Y" and offer to log in or sign up
 * with the invited email. The token is the proof: it was only sent by email.
 */
public class LookupOrganizationInvitationService implements LookupOrganizationInvitationUseCase {

    private final OrganizationInvitationRepository invitationRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public LookupOrganizationInvitationService(
        OrganizationInvitationRepository invitationRepository,
        OrganizationRepository organizationRepository,
        UserRepository userRepository,
        Clock clock
    ) {
        this.invitationRepository = Objects.requireNonNull(invitationRepository);
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public OrganizationInvitationDetails execute(LookupOrganizationInvitationQuery query) {
        OrganizationInvitation invitation = invitationRepository
            .findByTokenHash(SecretTokens.hashOf(query.token()))
            .filter(OrganizationInvitation::isPending)
            .orElseThrow(() -> new InvalidOrganizationInvitationException(Reason.INVALID));

        if (invitation.isExpired(clock.instant())) {
            throw new InvalidOrganizationInvitationException(Reason.EXPIRED);
        }

        Organization organization = organizationRepository.findById(invitation.getOrganizationId())
            .orElseThrow(() -> new InvalidOrganizationInvitationException(Reason.INVALID));
        User inviter = userRepository.findById(invitation.getInvitedBy())
            .orElseThrow(() -> new InvalidOrganizationInvitationException(Reason.INVALID));

        return new OrganizationInvitationDetails(
            organization.getName(),
            inviter.getFirstName(),
            inviter.getLastName(),
            invitation.getEmail().value(),
            invitation.getRole(),
            invitation.getExpiresAt()
        );
    }
}
