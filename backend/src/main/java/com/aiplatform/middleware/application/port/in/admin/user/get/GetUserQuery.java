package com.aiplatform.middleware.application.port.in.admin.user.get;

import java.util.Objects;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param userId      user to show
 * @param requesterId platform administrator asking
 */
public record GetUserQuery(UserId userId, UserId requesterId) {

    public GetUserQuery {
        Objects.requireNonNull(userId, "User id is required");
        Objects.requireNonNull(requesterId, "Requester id is required");
    }
}
