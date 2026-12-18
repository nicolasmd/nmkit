package com.aiplatform.middleware.application.service.admin;

import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;
import com.aiplatform.middleware.application.port.in.admin.user.get.GetUserQuery;
import com.aiplatform.middleware.application.port.in.admin.user.get.GetUserUseCase;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.user.UserRepository;

/** Detail of one user. Platform administrators only (see {@link PlatformAccessPolicy}). */
public class GetUserService implements GetUserUseCase {

    private final UserRepository userRepository;
    private final AdminUserViews views;
    private final PlatformAccessPolicy platformAccessPolicy;

    public GetUserService(UserRepository userRepository, AdminUserViews views, PlatformAccessPolicy platformAccessPolicy) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.views = Objects.requireNonNull(views);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
    }

    @Override
    public UserDetailView execute(GetUserQuery query) {
        platformAccessPolicy.requirePlatformAdmin(query.requesterId());

        return views.detail(userRepository.findById(query.userId())
            .orElseThrow(() -> new UserNotFoundException(query.userId())));
    }
}
