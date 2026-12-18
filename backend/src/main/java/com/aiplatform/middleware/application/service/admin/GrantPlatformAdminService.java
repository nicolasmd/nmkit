package com.aiplatform.middleware.application.service.admin;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.PlatformAdminRuleViolationException;
import com.aiplatform.middleware.application.port.in.admin.user.PlatformAdminRuleViolationException.Reason;
import com.aiplatform.middleware.application.port.in.admin.user.UserDetailView;
import com.aiplatform.middleware.application.port.in.admin.user.platformadmin.GrantPlatformAdminUseCase;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;

/**
 * Makes an active user a platform administrator. Already administrator:
 * nothing is written, no email. The user gets the admin rights at their
 * next login (their current session is closed: SessionRevalidationFilter).
 */
public class GrantPlatformAdminService implements GrantPlatformAdminUseCase {

    private final UserRepository userRepository;
    private final PlatformAccessPolicy platformAccessPolicy;
    private final AdminUserNotifier notifier;
    private final AdminUserViews views;
    private final Clock clock;

    public GrantPlatformAdminService(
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
        if (user.isPlatformAdmin()) {
            return views.detail(user);
        }
        if (!user.isActive()) {
            throw new PlatformAdminRuleViolationException(
                Reason.ACCOUNT_NOT_ACTIVE, "Only an active account can become platform administrator.");
        }

        Instant now = clock.instant();
        user.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, now);
        userRepository.save(user);
        notifier.changed(now, command.requesterId(), user, AuditAction.PLATFORM_ADMIN_GRANTED, EmailTemplate.PLATFORM_ADMIN_GRANTED);

        return views.detail(user);
    }
}
