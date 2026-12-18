package com.aiplatform.middleware.application.service.admin;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;
import com.aiplatform.middleware.application.port.in.admin.user.unsuspend.UnsuspendUserUseCase;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.user.User;

/**
 * Lifts the suspension of an account. Not suspended: nothing is written,
 * no email. Platform administrators only (see {@link PlatformAccessPolicy}).
 */
public class UnsuspendUserService implements UnsuspendUserUseCase {

    private final UserRepository userRepository;
    private final PlatformAccessPolicy platformAccessPolicy;
    private final AdminUserNotifier notifier;
    private final AdminUserViews views;
    private final Clock clock;

    public UnsuspendUserService(
        UserRepository userRepository,
        PlatformAccessPolicy platformAccessPolicy,
        AdminUserNotifier notifier,
        AdminUserViews views,
        Clock clock
    ) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
        this.notifier = Objects.requireNonNull(notifier);
        this.views = Objects.requireNonNull(views);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public UserDetailView execute(AdminUserCommand command) {
        platformAccessPolicy.requirePlatformAdmin(command.requesterId());

        User user = userRepository.findById(command.userId())
            .orElseThrow(() -> new UserNotFoundException(command.userId()));

        Instant now = clock.instant();
        if (user.unsuspend(now)) {
            userRepository.save(user);
            notifier.changed(now, command.requesterId(), user, AuditAction.USER_UNSUSPENDED, EmailTemplate.ACCOUNT_REACTIVATED);
        }

        return views.detail(user);
    }
}
