package com.aiplatform.middleware.application.service.admin;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;
import com.aiplatform.middleware.application.port.in.admin.user.UserSummaryView;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.User;

/** Builds the administration detail of a user, with their organizations (two queries). */
public class AdminUserViews {

    private final OrganizationMembershipRepository membershipRepository;
    private final OrganizationRepository organizationRepository;

    public AdminUserViews(
        OrganizationMembershipRepository membershipRepository,
        OrganizationRepository organizationRepository
    ) {
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.organizationRepository = Objects.requireNonNull(organizationRepository);
    }

    public UserDetailView detail(User user) {
        List<OrganizationMembership> memberships = membershipRepository.findByUserId(user.getId());

        Map<OrganizationId, Organization> organizations = organizationRepository
            .findAllByIds(memberships.stream().map(OrganizationMembership::getOrganizationId).toList())
            .stream()
            .collect(Collectors.toMap(Organization::getId, Function.identity()));

        List<UserDetailView.Membership> views = memberships.stream()
            .sorted(Comparator.comparing(OrganizationMembership::getCreatedAt))
            .map(membership -> {
                Organization organization = organizations.get(membership.getOrganizationId());
                return new UserDetailView.Membership(
                    membership.getOrganizationId().value(),
                    organization == null ? null : organization.getName(),
                    organization == null ? null : organization.getStatus(),
                    membership.getRole(),
                    membership.getStatus(),
                    membership.getCreatedAt()
                );
            })
            .toList();

        return new UserDetailView(
            UserSummaryView.from(user),
            user.getEmailVerifiedAt().orElse(null),
            user.getMarketingEmailsUnsubscribedAt().orElse(null),
            user.getUpdatedAt(),
            views
        );
    }
}
