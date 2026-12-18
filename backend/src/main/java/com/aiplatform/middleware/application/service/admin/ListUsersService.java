package com.aiplatform.middleware.application.service.admin;

import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.user.UserSummaryView;
import com.aiplatform.middleware.application.port.in.admin.user.list.ListUsersQuery;
import com.aiplatform.middleware.application.port.in.admin.user.list.ListUsersResult;
import com.aiplatform.middleware.application.port.in.admin.user.list.ListUsersUseCase;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.port.out.user.UserSearchCriteria;

/**
 * Lists the users, newest first, with optional filters.
 * Platform administrators only (see {@link PlatformAccessPolicy}).
 */
public class ListUsersService implements ListUsersUseCase {

    private final UserRepository userRepository;
    private final PlatformAccessPolicy platformAccessPolicy;

    public ListUsersService(UserRepository userRepository, PlatformAccessPolicy platformAccessPolicy) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
    }

    @Override
    public ListUsersResult execute(ListUsersQuery query) {
        platformAccessPolicy.requirePlatformAdmin(query.requesterId());

        UserSearchCriteria criteria = new UserSearchCriteria(query.text(), query.status(), query.platformAdminOnly());

        return new ListUsersResult(
            userRepository.findPage(criteria, query.page(), query.size()).stream()
                .map(UserSummaryView::from)
                .toList(),
            query.page(),
            query.size(),
            userRepository.count(criteria)
        );
    }
}
