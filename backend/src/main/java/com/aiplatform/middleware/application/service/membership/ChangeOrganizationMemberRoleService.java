package com.aiplatform.middleware.application.service.membership;

import java.time.Clock;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.LastOrganizationAdministratorException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationMemberNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.changerole.ChangeOrganizationMemberRoleCommand;
import com.aiplatform.middleware.application.port.in.organization.member.changerole.ChangeOrganizationMemberRoleUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;

/**
 * Changes the role of a member. Only active administrators with a verified
 * email may do so (see {@link OrganizationAccessPolicy#requireManageableOrganization}).
 * <p>
 * An administrator may demote themselves, but the last active administrator
 * cannot be demoted: the organization would have nobody left to manage it.
 * The organization row is locked first, so two administrators demoting each
 * other at the same time cannot both pass that check.
 */
public class ChangeOrganizationMemberRoleService implements ChangeOrganizationMemberRoleUseCase {

    private final OrganizationAccessPolicy accessPolicy;
    private final EmailVerificationPolicy emailVerificationPolicy;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMembershipRepository membershipRepository;
    private final OrganizationMemberViews memberViews;
    private final Clock clock;

    public ChangeOrganizationMemberRoleService(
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
    public OrganizationMemberView execute(ChangeOrganizationMemberRoleCommand command) {
        OrganizationId organizationId = command.organizationId();

        emailVerificationPolicy.requireVerified(command.requesterId());
        accessPolicy.requireManageableOrganization(organizationId, command.requesterId());
        organizationRepository.lockById(organizationId);

        OrganizationMembership membership = membershipRepository
            .findByOrganizationIdAndUserId(organizationId, command.userId())
            .orElseThrow(() -> new OrganizationMemberNotFoundException(organizationId, command.userId()));

        boolean demotesActiveAdministrator = membership.isAdministrator()
            && command.role() != OrganizationRole.ADMIN;

        if (demotesActiveAdministrator
            && membershipRepository.countActiveAdministrators(organizationId) <= 1) {
            throw new LastOrganizationAdministratorException(organizationId, command.userId());
        }

        if (membership.changeRole(command.role(), clock.instant())) {
            membershipRepository.save(membership);
        }

        return memberViews.of(membership);
    }
}
