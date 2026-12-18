package com.aiplatform.middleware.application.service.admin;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;
import com.aiplatform.middleware.application.port.in.admin.user.platformadmin.RevokePlatformAdminUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.user.User;

/**
 * Removes the platform administrator role. Not one's own, not the last
 * active administrator. Not administrator: nothing is written, no email.
 * The session of the former administrator is closed (SessionRevalidationFilter).
 */
public class RevokePlatformAdminService implements RevokePlatformAdminUseCase {

    private final UserRepository userRepository;
    private final PlatformAdminGuard guard;
    private final AdminUserNotifier notifier;
    private final AdminUserViews views;
    private final Clock clock;

    public RevokePlatformAdminService(
        UserRepository userRepository,
        PlatformAdminGuard guard,
        AdminUserNotifier notifier,
        AdminUserViews views,
        Clock clock
    ) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.guard = Objects.requireNonNull(guard);
        this.notifier = Objects.requireNonNull(notifier);
        this.views = Objects.requireNonNull(views);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public UserDetailView execute(AdminUserCommand command) {
        User user = guard.checkRemoval(command.requesterId(), command.userId());

        Instant now = clock.instant();
        if (user.revokePlatformRole(now)) {
            userRepository.save(user);
            notifier.changed(now, command.requesterId(), user, AuditAction.PLATFORM_ADMIN_REVOKED, EmailTemplate.PLATFORM_ADMIN_REVOKED);
        }

        return views.detail(user);
    }
}
