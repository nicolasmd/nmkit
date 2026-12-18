package com.aiplatform.middleware.application.service.membership;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Builds {@link OrganizationMemberView}s: loads the users of the memberships
 * (one query for a whole list) and joins them.
 * <p>
 * Application-level helper shared by the member services; no port of its own.
 */
public class OrganizationMemberViews {

    private final UserRepository userRepository;

    public OrganizationMemberViews(UserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository);
    }

    public OrganizationMemberView of(OrganizationMembership membership) {
        User user = userRepository.findById(membership.getUserId())
            .orElseThrow(() -> missingUser(membership.getUserId()));

        return OrganizationMemberView.from(membership, user);
    }

    /** Keeps the order of {@code memberships}. */
    public List<OrganizationMemberView> of(List<OrganizationMembership> memberships) {
        if (memberships.isEmpty()) {
            return List.of();
        }

        List<UserId> userIds = memberships.stream()
            .map(OrganizationMembership::getUserId)
            .toList();

        Map<UserId, User> usersById = userRepository.findAllByIds(userIds)
            .stream()
            .collect(Collectors.toMap(User::getId, Function.identity()));

        return memberships.stream()
            .map(membership -> {
                User user = usersById.get(membership.getUserId());
                if (user == null) {
                    throw missingUser(membership.getUserId());
                }
                return OrganizationMemberView.from(membership, user);
            })
            .toList();
    }

    // The foreign key makes this impossible: a data integrity problem, not a client error
    private static IllegalStateException missingUser(UserId userId) {
        return new IllegalStateException("Membership references a missing user: " + userId.value());
    }
}
