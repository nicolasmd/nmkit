package com.aiplatform.middleware.application.service.membership;

import java.time.Clock;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.OrganizationMemberNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.reactivate.ReactivateOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.reactivate.ReactivateOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.organization.OrganizationId;

/**
 * Reactivates a suspended member, with the role they had. Only active
 * administrators with a verified email may do so. No lock needed:
 * reactivating never removes an administrator.
 */
public class ReactivateOrganizationMemberService implements ReactivateOrganizationMemberUseCase {

    private final OrganizationAccessPolicy accessPolicy;
    private final EmailVerificationPolicy emailVerificationPolicy;
    private final OrganizationMembershipRepository membershipRepository;
    private final OrganizationMemberViews memberViews;
    private final Clock clock;

    public ReactivateOrganizationMemberService(
        OrganizationAccessPolicy accessPolicy,
        EmailVerificationPolicy emailVerificationPolicy,
        OrganizationMembershipRepository membershipRepository,
        OrganizationMemberViews memberViews,
        Clock clock
    ) {
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
        this.emailVerificationPolicy = Objects.requireNonNull(emailVerificationPolicy);
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.memberViews = Objects.requireNonNull(memberViews);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public OrganizationMemberView execute(ReactivateOrganizationMemberCommand command) {
        OrganizationId organizationId = command.organizationId();

        emailVerificationPolicy.requireVerified(command.requesterId());
        accessPolicy.requireManageableOrganization(organizationId, command.requesterId());

        OrganizationMembership membership = membershipRepository
            .findByOrganizationIdAndUserId(organizationId, command.userId())
            .orElseThrow(() -> new OrganizationMemberNotFoundException(organizationId, command.userId()));

        if (membership.reactivate(clock.instant())) {
            membershipRepository.save(membership);
        }

        return memberViews.of(membership);
    }
}
