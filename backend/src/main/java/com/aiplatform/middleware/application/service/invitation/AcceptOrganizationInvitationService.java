package com.aiplatform.middleware.application.service.invitation;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.application.port.in.organization.InvalidOrganizationInvitationException;
import com.aiplatform.middleware.application.port.in.organization.InvalidOrganizationInvitationException.Reason;
import com.aiplatform.middleware.application.port.in.organization.InvitationEmailMismatchException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationSuspendedException;
import com.aiplatform.middleware.application.port.in.organization.invitation.accept.AcceptOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.organization.invitation.accept.AcceptOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.invitation.InvitationStatus;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitation;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.User;

/**
 * Accepts an invitation: the logged-in user joins the organization with the
 * invited role.
 * <ul>
 *   <li>Only the account with the invited email can accept: a forwarded
 *       link is useless to anyone else.</li>
 *   <li>Opening the link proves the user owns the address: an unverified
 *       email becomes verified, and pending verification links are dropped.</li>
 *   <li>Idempotent for the user who accepted (second click on the link).</li>
 *   <li>A user who is already a member keeps their membership as it is: a
 *       suspended member is not reactivated by an invitation.</li>
 * </ul>
 * No email verification is required beforehand: accepting is the proof.
 */
public class AcceptOrganizationInvitationService implements AcceptOrganizationInvitationUseCase {

    private final OrganizationInvitationRepository invitationRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository verificationTokenRepository;
    private final Clock clock;

    public AcceptOrganizationInvitationService(
        OrganizationInvitationRepository invitationRepository,
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository membershipRepository,
        UserRepository userRepository,
        EmailVerificationTokenRepository verificationTokenRepository,
        Clock clock
    ) {
        this.invitationRepository = Objects.requireNonNull(invitationRepository);
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.verificationTokenRepository = Objects.requireNonNull(verificationTokenRepository);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public OrganizationMemberView execute(AcceptOrganizationInvitationCommand command) {
        Instant now = clock.instant();

        // Locked: a double click must not create the membership twice
        OrganizationInvitation invitation = invitationRepository
            .findByTokenHashForUpdate(SecretTokens.hashOf(command.token()))
            .orElseThrow(() -> new InvalidOrganizationInvitationException(Reason.INVALID));

        User user = userRepository.findById(command.requesterId())
            .orElseThrow(() -> new UserNotFoundException(command.requesterId()));

        if (invitation.getStatus() == InvitationStatus.ACCEPTED
            && invitation.getAcceptedBy().equals(Optional.of(user.getId()))) {
            return membershipRepository
                .findByOrganizationIdAndUserId(invitation.getOrganizationId(), user.getId())
                .map(membership -> OrganizationMemberView.from(membership, user))
                .orElseThrow(() -> new InvalidOrganizationInvitationException(Reason.INVALID));
        }

        if (!invitation.isPending()) {
            throw new InvalidOrganizationInvitationException(Reason.INVALID);
        }
        if (invitation.isExpired(now)) {
            throw new InvalidOrganizationInvitationException(Reason.EXPIRED);
        }
        if (!user.getEmail().equals(invitation.getEmail())) {
            throw new InvitationEmailMismatchException(user.getId());
        }

        Organization organization = organizationRepository.findById(invitation.getOrganizationId())
            .orElseThrow(() -> new InvalidOrganizationInvitationException(Reason.INVALID));
        if (organization.isSuspended()) {
            throw new OrganizationSuspendedException(organization.getId());
        }

        OrganizationMembership membership = membershipRepository
            .findByOrganizationIdAndUserId(organization.getId(), user.getId())
            .orElseGet(() -> {
                OrganizationMembership created = OrganizationMembership.create(
                    organization.getId(), user.getId(), invitation.getRole(), now);
                membershipRepository.save(created);
                return created;
            });

        invitation.accept(user.getId(), now);
        invitationRepository.save(invitation);

        if (user.verifyEmail(now)) {
            userRepository.save(user);
            // The verification links sent at signup are now pointless
            verificationTokenRepository.deleteUnusedByUserId(user.getId());
        }

        return OrganizationMemberView.from(membership, user);
    }
}
