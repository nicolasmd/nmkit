package com.aiplatform.middleware.application.port.in.user.create;

import java.time.Instant;
import java.util.UUID;

import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserStatus;

public record CreateUserResult(
    UUID id,
    String email,
    String firstName,
    String lastName,
    UserStatus status,
    Instant createdAt
) {
    public static CreateUserResult from(User user) {
        return new CreateUserResult(
            user.getId().value(),
            user.getEmail().value(),
            user.getFirstName(),
            user.getLastName(),
            user.getStatus(),
            user.getCreatedAt()
        );
    }
}
