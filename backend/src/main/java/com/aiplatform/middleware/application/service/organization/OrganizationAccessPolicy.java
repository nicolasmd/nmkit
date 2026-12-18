package com.aiplatform.middleware.application.service.organization;

import java.util.Objects;

import com.aiplatform.middleware.application.port.in.organization.OrganizationAccessDeniedException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationSuspendedException;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Access rules on an organization, shared by the organization use cases.
 * <ul>
 *   <li>Reading requires an <b>active membership</b>.</li>
 *   <li>Any modification of the organization (update, status, members...)
 *       requires an <b>active ADMIN membership</b> on an organization that is
 *       <b>not suspended</b> by the platform.</li>
 * </ul>
 * Checks run in this order, so a non-member never learns more than "not found":
 * <ol>
 *   <li>non-member or suspended member: {@link OrganizationNotFoundException} (404);</li>
 *   <li>active member lacking the ADMIN role: {@link OrganizationAccessDeniedException} (403);</li>
 *   <li>suspended organization: {@link OrganizationSuspendedException} (403).</li>
 * </ol>
 * An {@code INACTIVE} organization stays manageable: its administrators chose
 * that status and must be able to activate it again.
 * <p>
 * This is an application-level helper, not a use case: it is injected into
 * services and has no port of its own.
 */
public class OrganizationAccessPolicy {

    private final OrganizationMembershipRepository membershipRepository;
    private final OrganizationRepository organizationRepository;

    public OrganizationAccessPolicy(
        OrganizationMembershipRepository membershipRepository,
        OrganizationRepository organizationRepository
    ) {
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
    }

    /**
     * @return the requester's active membership
     * @throws OrganizationNotFoundException if the requester is not an active member
     */
    public OrganizationMembership requireActiveMember(OrganizationId organizationId, UserId requesterId) {
        return membershipRepository
            .findByOrganizationIdAndUserId(organizationId, requesterId)
            .filter(OrganizationMembership::isActive)
            .orElseThrow(() -> new OrganizationNotFoundException(organizationId));
    }

    /**
     * Entry point of every use case that modifies an organization.
     *
     * @return the organization, which the requester may modify
     * @throws OrganizationNotFoundException     if the requester is not an active member,
     *                                           or the organization does not exist
     * @throws OrganizationAccessDeniedException if the requester is a member but not ADMIN
     * @throws OrganizationSuspendedException    if the platform suspended the organization
     */
    public Organization requireManageableOrganization(OrganizationId organizationId, UserId requesterId) {
        requireAdministrator(organizationId, requesterId);

        Organization organization = organizationRepository.findById(organizationId)
            .orElseThrow(() -> new OrganizationNotFoundException(organizationId));

        if (organization.isSuspended()) {
            throw new OrganizationSuspendedException(organizationId);
        }

        return organization;
    }

    /**
     * Administrator-only reads (such as pending invitations): unlike
     * {@link #requireManageableOrganization}, allowed on a suspended organization.
     *
     * @return the requester's active ADMIN membership
     * @throws OrganizationNotFoundException     if the requester is not an active member
     * @throws OrganizationAccessDeniedException if the requester is a member but not ADMIN
     */
    public OrganizationMembership requireAdministrator(OrganizationId organizationId, UserId requesterId) {
        OrganizationMembership membership = requireActiveMember(organizationId, requesterId);

        if (!membership.isAdministrator()) {
            throw new OrganizationAccessDeniedException(organizationId, requesterId);
        }

        return membership;
    }
}
