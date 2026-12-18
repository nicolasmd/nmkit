package com.aiplatform.middleware.application.service.invitation;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.invitation.OrganizationInvitationView;
import com.aiplatform.middleware.application.port.in.organization.invitation.list.GetOrganizationInvitationsQuery;
import com.aiplatform.middleware.application.port.in.organization.invitation.list.GetOrganizationInvitationsUseCase;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;

/**
 * Lists the pending invitations of an organization, expired ones included
 * (flagged), so administrators can resend them. Administrators only: the
 * invited addresses are personal data of people who are not members.
 */
public class GetOrganizationInvitationsService implements GetOrganizationInvitationsUseCase {

    private final OrganizationAccessPolicy accessPolicy;
    private final OrganizationInvitationRepository invitationRepository;
    private final Clock clock;

    public GetOrganizationInvitationsService(
        OrganizationAccessPolicy accessPolicy,
        OrganizationInvitationRepository invitationRepository,
        Clock clock
    ) {
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
        this.invitationRepository = Objects.requireNonNull(invitationRepository);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public List<OrganizationInvitationView> execute(GetOrganizationInvitationsQuery query) {
        accessPolicy.requireAdministrator(query.organizationId(), query.requesterId());

        Instant now = clock.instant();
        return invitationRepository.findPendingByOrganizationId(query.organizationId())
            .stream()
            .map(invitation -> OrganizationInvitationView.from(invitation, now))
            .toList();
    }
}
