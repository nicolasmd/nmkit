package com.aiplatform.middleware.application.service.admin;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.aiplatform.middleware.application.port.in.admin.organization.OrganizationDetailView;
import com.aiplatform.middleware.application.port.in.admin.organization.get.GetOrganizationDetailsQuery;
import com.aiplatform.middleware.application.port.in.admin.organization.get.GetOrganizationDetailsUseCase;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.invitation.OrganizationInvitationView;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Detail of one organization: its members (users loaded in one query) and
 * its pending invitations. Platform administrators only (see
 * {@link PlatformAccessPolicy}); whatever the organization status.
 */
public class GetOrganizationDetailsService implements GetOrganizationDetailsUseCase {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final OrganizationInvitationRepository invitationRepository;
    private final PlatformAccessPolicy platformAccessPolicy;
    private final Clock clock;

    public GetOrganizationDetailsService(
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository membershipRepository,
        UserRepository userRepository,
        OrganizationInvitationRepository invitationRepository,
        PlatformAccessPolicy platformAccessPolicy,
        Clock clock
    ) {
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.invitationRepository = Objects.requireNonNull(invitationRepository);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public OrganizationDetailView execute(GetOrganizationDetailsQuery query) {
        platformAccessPolicy.requirePlatformAdmin(query.requesterId());

        Organization organization = organizationRepository.findById(query.organizationId())
            .orElseThrow(() -> new OrganizationNotFoundException(query.organizationId()));

        Instant now = clock.instant();
        List<OrganizationInvitationView> invitations = invitationRepository
            .findPendingByOrganizationId(organization.getId())
            .stream()
            .map(invitation -> OrganizationInvitationView.from(invitation, now))
            .toList();

        return new OrganizationDetailView(
            OrganizationView.from(organization),
            members(membershipRepository.findByOrganizationId(organization.getId())),
            invitations
        );
    }

    /** Keeps the order of {@code memberships} (oldest first). */
    private List<OrganizationDetailView.Member> members(List<OrganizationMembership> memberships) {
        if (memberships.isEmpty()) {
            return List.of();
        }

        Map<UserId, User> users = userRepository
            .findAllByIds(memberships.stream().map(OrganizationMembership::getUserId).toList())
            .stream()
            .collect(Collectors.toMap(User::getId, Function.identity()));

        return memberships.stream()
            .map(membership -> {
                User user = users.get(membership.getUserId());
                if (user == null) {
                    // The foreign key makes this impossible: a data integrity problem
                    throw new IllegalStateException(
                        "Membership references a missing user: " + membership.getUserId().value());
                }
                return new OrganizationDetailView.Member(
                    user.getId().value(),
                    user.getEmail().value(),
                    user.getFirstName(),
                    user.getLastName(),
                    membership.getRole(),
                    membership.getStatus(),
                    user.getStatus(),
                    user.isPlatformAdmin(),
                    membership.getCreatedAt()
                );
            })
            .toList();
    }
}
