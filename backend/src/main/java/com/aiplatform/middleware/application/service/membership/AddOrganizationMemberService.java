package com.aiplatform.middleware.application.service.membership;

import java.time.Clock;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.organization.OrganizationMembershipAlreadyExistsException;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Adds a user to an organization. Only its active administrators may do so
 * (see {@link OrganizationAccessPolicy#requireManageableOrganization}),
 * and only once they have verified their email.
 */
public class AddOrganizationMemberService implements AddOrganizationMemberUseCase {

    private final OrganizationAccessPolicy accessPolicy;
    private final EmailVerificationPolicy emailVerificationPolicy;
    private final UserRepository userRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final Clock clock;

    public AddOrganizationMemberService(
        OrganizationAccessPolicy accessPolicy,
        EmailVerificationPolicy emailVerificationPolicy,
        UserRepository userRepository,
        OrganizationMembershipRepository membershipRepository,
        Clock clock
    ) {
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
        this.emailVerificationPolicy = Objects.requireNonNull(emailVerificationPolicy);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public OrganizationMemberView execute(
        AddOrganizationMemberCommand command
    ) {
        OrganizationId organizationId = command.organizationId();
        UserId userId = command.userId();

        // About the requester only: reveals nothing about the organization
        emailVerificationPolicy.requireVerified(command.requesterId());

        // Also checks that the organization exists and is not suspended
        accessPolicy.requireManageableOrganization(organizationId, command.requesterId());

        User user = this.userRepository.findById(userId)
            .orElseThrow(() -> new UserNotFoundException(userId));

        if (this.membershipRepository.existsByOrganizationIdAndUserId(
            organizationId,
            userId
        )) {
            throw new OrganizationMembershipAlreadyExistsException(
                organizationId,
                userId
            );
        }

        OrganizationMembership membership = OrganizationMembership.create(
            organizationId,
            userId,
            command.role(),
            this.clock.instant()
        );

        this.membershipRepository.save(membership);

        return OrganizationMemberView.from(membership, user);
    }
}
