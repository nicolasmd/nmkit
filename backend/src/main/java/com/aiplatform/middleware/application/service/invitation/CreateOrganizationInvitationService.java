package com.aiplatform.middleware.application.service.invitation;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.OrganizationMembershipAlreadyExistsException;
import com.aiplatform.middleware.application.port.in.organization.invitation.OrganizationInvitationView;
import com.aiplatform.middleware.application.port.in.organization.invitation.create.CreateOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.organization.invitation.create.CreateOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitation;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;

/**
 * Invites an email address to join an organization. Only active
 * administrators with a verified email may do so.
 * <ul>
 *   <li>The same flow applies whether the address has an account or not:
 *       the response never tells the administrator.</li>
 *   <li>Inviting an address that already has a pending invitation replaces
 *       it (new link, new expiry date): this is how an invitation is resent.</li>
 *   <li>Inviting a user who is already a member (active or suspended) is
 *       refused; that information is already in the member list.</li>
 * </ul>
 * The invitation and its email are written in the same transaction (outbox).
 */
public class CreateOrganizationInvitationService implements CreateOrganizationInvitationUseCase {

    private final OrganizationAccessPolicy accessPolicy;
    private final EmailVerificationPolicy emailVerificationPolicy;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final OrganizationInvitationRepository invitationRepository;
    private final UserRepository userRepository;
    private final SecureTokenGenerator tokenGenerator;
    private final EmailOutbox emailOutbox;
    private final Clock clock;
    private final Duration validity;

    public CreateOrganizationInvitationService(
        OrganizationAccessPolicy accessPolicy,
        EmailVerificationPolicy emailVerificationPolicy,
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository membershipRepository,
        OrganizationInvitationRepository invitationRepository,
        UserRepository userRepository,
        SecureTokenGenerator tokenGenerator,
        EmailOutbox emailOutbox,
        Clock clock,
        Duration validity
    ) {
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
        this.emailVerificationPolicy = Objects.requireNonNull(emailVerificationPolicy);
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.invitationRepository = Objects.requireNonNull(invitationRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.tokenGenerator = Objects.requireNonNull(tokenGenerator);
        this.emailOutbox = Objects.requireNonNull(emailOutbox);
        this.clock = Objects.requireNonNull(clock);
        this.validity = Objects.requireNonNull(validity);
    }

    @Override
    public OrganizationInvitationView execute(CreateOrganizationInvitationCommand command) {
        OrganizationId organizationId = command.organizationId();
        Email email = new Email(command.email());
        Instant now = clock.instant();

        emailVerificationPolicy.requireVerified(command.requesterId());
        Organization organization =
            accessPolicy.requireManageableOrganization(organizationId, command.requesterId());

        // Two administrators inviting the same address at once would both
        // replace the pending invitation and break its uniqueness
        organizationRepository.lockById(organizationId);

        userRepository.findByEmail(email)
            .filter(user -> membershipRepository.existsByOrganizationIdAndUserId(organizationId, user.getId()))
            .ifPresent(user -> {
                throw new OrganizationMembershipAlreadyExistsException(organizationId, user.getId());
            });

        invitationRepository.findPendingByOrganizationIdAndEmail(organizationId, email)
            .ifPresent(previous -> {
                previous.revoke(now);
                invitationRepository.save(previous);
            });

        User inviter = userRepository.findById(command.requesterId())
            .orElseThrow(() -> new UserNotFoundException(command.requesterId()));

        String rawToken = tokenGenerator.generate();
        OrganizationInvitation invitation = OrganizationInvitation.issue(
            organizationId, email, command.role(), inviter.getId(), rawToken, now, validity);
        invitationRepository.save(invitation);

        // Only the hash is stored; the raw value travels in the email only
        emailOutbox.enqueue(new EmailMessage(
            email,
            EmailTemplate.ORGANIZATION_INVITATION,
            Map.of(
                "organizationName", organization.getName(),
                "inviterName", inviter.getFirstName() + " " + inviter.getLastName(),
                "role", command.role().name(),
                "token", rawToken
            )
        ));

        return OrganizationInvitationView.from(invitation, now);
    }
}
