package com.aiplatform.middleware.application.port.in.admin.user;

import java.time.Instant;
import java.util.UUID;

import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserStatus;

/** A user as shown in the platform administration list. */
public record UserSummaryView(
    UUID id,
    String email,
    String firstName,
    String lastName,
    UserStatus status,
    boolean platformAdmin,
    boolean emailVerified,
    Instant createdAt
) {
    public static UserSummaryView from(User user) {
        return new UserSummaryView(
            user.getId().value(),
            user.getEmail().value(),
            user.getFirstName(),
            user.getLastName(),
            user.getStatus(),
            user.isPlatformAdmin(),
            user.isEmailVerified(),
            user.getCreatedAt()
        );
    }
}
