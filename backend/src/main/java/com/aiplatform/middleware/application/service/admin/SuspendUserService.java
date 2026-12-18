package com.aiplatform.middleware.application.service.admin;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.PlatformAdminRuleViolationException;
import com.aiplatform.middleware.application.port.in.admin.user.PlatformAdminRuleViolationException.Reason;
import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;
import com.aiplatform.middleware.application.port.in.admin.user.suspend.SuspendUserUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserStatus;

/**
 * Suspends an account. Not oneself, not the last active administrator, not
 * a closed account. Already suspended: nothing is written, no email.
 * The sessions of the user end on their next request (SessionRevalidationFilter).
 */
public class SuspendUserService implements SuspendUserUseCase {

    private final UserRepository userRepository;
    private final PlatformAdminGuard guard;
    private final AdminUserNotifier notifier;
    private final AdminUserViews views;
    private final Clock clock;

    public SuspendUserService(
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
        if (user.getStatus() == UserStatus.INACTIVE) {
            throw new PlatformAdminRuleViolationException(
                Reason.ACCOUNT_NOT_ACTIVE, "A closed account cannot be suspended.");
        }

        Instant now = clock.instant();
        if (user.suspend(now)) {
            userRepository.save(user);
            notifier.changed(now, command.requesterId(), user, AuditAction.USER_SUSPENDED, EmailTemplate.ACCOUNT_SUSPENDED);
        }

        return views.detail(user);
    }
}
