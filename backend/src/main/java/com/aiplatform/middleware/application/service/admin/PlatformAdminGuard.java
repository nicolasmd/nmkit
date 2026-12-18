package com.aiplatform.middleware.application.service.admin;

import java.util.List;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.admin.PlatformAccessDeniedException;
import com.aiplatform.middleware.application.port.in.admin.user.PlatformAdminRuleViolationException;
import com.aiplatform.middleware.application.port.in.admin.user.PlatformAdminRuleViolationException.Reason;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Safety rules of the actions that can remove an active administrator
 * (suspension, role removal): never on oneself, never the last one.
 */
public class PlatformAdminGuard {

    private final UserRepository userRepository;
    private final PlatformAccessPolicy platformAccessPolicy;

    public PlatformAdminGuard(UserRepository userRepository, PlatformAccessPolicy platformAccessPolicy) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.platformAccessPolicy = Objects.requireNonNull(platformAccessPolicy);
    }

    /**
     * Locks the active administrators first, then checks the requester: a
     * concurrent removal (of the target, or of the requester) is seen in full.
     *
     * @return the target user, which the caller may now remove from the
     *         active administrators
     */
    User checkRemoval(UserId requesterId, UserId targetId) {
        List<User> activeAdmins = userRepository.lockActivePlatformAdmins();
        platformAccessPolicy.requirePlatformAdmin(requesterId);
        // Read before the lock could be stale: the locked list is the truth
        if (activeAdmins.stream().noneMatch(admin -> admin.getId().equals(requesterId))) {
            throw new PlatformAccessDeniedException(requesterId);
        }

        if (requesterId.equals(targetId)) {
            throw new PlatformAdminRuleViolationException(
                Reason.SELF_ACTION, "You cannot do this on your own account. Ask another administrator.");
        }

        User target = userRepository.findById(targetId)
            .orElseThrow(() -> new UserNotFoundException(targetId));

        boolean targetIsActiveAdmin = activeAdmins.stream().anyMatch(admin -> admin.getId().equals(targetId));
        if (targetIsActiveAdmin && activeAdmins.size() <= 1) {
            // Unreachable while self-action is refused, kept as a last guard
            throw new PlatformAdminRuleViolationException(
                Reason.LAST_ACTIVE_ADMIN, "The platform must keep at least one active administrator.");
        }
        return target;
    }
}
