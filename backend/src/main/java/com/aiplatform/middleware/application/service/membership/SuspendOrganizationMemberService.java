package com.aiplatform.middleware.application.service.membership;

import java.time.Clock;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.CannotSuspendYourselfException;
import com.aiplatform.middleware.application.port.in.organization.LastOrganizationAdministratorException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationMemberNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.suspend.SuspendOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.suspend.SuspendOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.organization.OrganizationId;

/**
 * Suspends a member: they lose access to the organization on their next
 * request, but stay listed so an administrator can reactivate them.
 * Only active administrators with a verified email may do so.
 * <p>
 * An administrator cannot suspend themselves, and the last active
 * administrator cannot be suspended (the organization row is locked
 * first, as for role changes).
 */
public class SuspendOrganizationMemberService implements SuspendOrganizationMemberUseCase {

    private final OrganizationAccessPolicy accessPolicy;
    private final EmailVerificationPolicy emailVerificationPolicy;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final OrganizationMemberViews memberViews;
    private final Clock clock;

    public SuspendOrganizationMemberService(
        OrganizationAccessPolicy accessPolicy,
        EmailVerificationPolicy emailVerificationPolicy,
        OrganizationRepository organizationRepository,
        OrganizationMembershipRepository membershipRepository,
        OrganizationMemberViews memberViews,
        Clock clock
    ) {
        this.accessPolicy = Objects.requireNonNull(accessPolicy);
        this.emailVerificationPolicy = Objects.requireNonNull(emailVerificationPolicy);
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.memberViews = Objects.requireNonNull(memberViews);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public OrganizationMemberView execute(SuspendOrganizationMemberCommand command) {
        OrganizationId organizationId = command.organizationId();

        emailVerificationPolicy.requireVerified(command.requesterId());
        accessPolicy.requireManageableOrganization(organizationId, command.requesterId());
        organizationRepository.lockById(organizationId);

        OrganizationMembership membership = membershipRepository
            .findByOrganizationIdAndUserId(organizationId, command.userId())
            .orElseThrow(() -> new OrganizationMemberNotFoundException(organizationId, command.userId()));

        if (command.userId().equals(command.requesterId())) {
            throw new CannotSuspendYourselfException(organizationId, command.userId());
        }

        // Cannot happen while the requester is an active administrator
        // themselves; kept so the invariant does not depend on that.
        if (membership.isAdministrator()
            && membershipRepository.countActiveAdministrators(organizationId) <= 1) {
            throw new LastOrganizationAdministratorException(organizationId, command.userId());
        }

        if (membership.suspend(clock.instant())) {
            membershipRepository.save(membership);
        }

        return memberViews.of(membership);
    }
}
