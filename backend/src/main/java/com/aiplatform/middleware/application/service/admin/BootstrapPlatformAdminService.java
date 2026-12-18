package com.aiplatform.middleware.application.service.admin;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminCommand;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminResult;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminUseCase;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;

public class BootstrapPlatformAdminService implements BootstrapPlatformAdminUseCase {

    private final UserRepository userRepository;
    private final Clock clock;
    private final AuditLog auditLog;

    public BootstrapPlatformAdminService(UserRepository userRepository, Clock clock, AuditLog auditLog) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.clock = Objects.requireNonNull(clock);
        this.auditLog = Objects.requireNonNull(auditLog);
    }

    @Override
    public BootstrapPlatformAdminResult execute(BootstrapPlatformAdminCommand command) {
        Email email = new Email(command.email());

        Optional<User> found = userRepository.findByEmail(email);
        if (found.isEmpty()) {
            return BootstrapPlatformAdminResult.USER_NOT_FOUND;
        }

        User user = found.get();
        Instant now = clock.instant();
        if (!user.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, now)) {
            return BootstrapPlatformAdminResult.ALREADY_ADMIN;
        }

        userRepository.save(user);
        auditLog.record(AuditEvent.record(
            now, null, AuditAction.PLATFORM_ADMIN_BOOTSTRAPPED, AuditTargetType.USER,
            user.getId().value().toString(),
            Map.of("email", user.getEmail().value(), "source", "bootstrap")));
        return BootstrapPlatformAdminResult.PROMOTED;
    }
}
