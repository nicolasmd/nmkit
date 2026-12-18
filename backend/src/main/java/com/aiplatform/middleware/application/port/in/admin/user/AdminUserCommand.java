package com.aiplatform.middleware.application.port.in.admin.user;

import java.util.Objects;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * Action of a platform administrator on one user (suspend, unsuspend,
 * grant or revoke the platform administrator role).
 *
 * @param userId      user acted upon
 * @param requesterId platform administrator performing the action
 */
public record AdminUserCommand(UserId userId, UserId requesterId) {

    public AdminUserCommand {
        Objects.requireNonNull(userId, "User id is required");
        Objects.requireNonNull(requesterId, "Requester id is required");
    }
}
