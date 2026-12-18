package com.aiplatform.middleware.application.port.in.user.update;

import java.time.Instant;
import java.util.UUID;

import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserStatus;

public record UpdateUserResult(
    UUID id,
    String email,
    String firstName,
    String lastName,
    UserStatus status,
    Instant createdAt,
    Instant updatedAt
) {
    public static UpdateUserResult from(User user) {
        return new UpdateUserResult(
            user.getId().value(),
            user.getEmail().value(),
            user.getFirstName(),
            user.getLastName(),
            user.getStatus(),
            user.getCreatedAt(),
            user.getUpdatedAt()
        );
    }
}