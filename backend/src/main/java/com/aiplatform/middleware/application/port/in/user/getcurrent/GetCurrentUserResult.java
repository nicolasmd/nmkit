package com.aiplatform.middleware.application.port.in.user.getcurrent;

import java.time.Instant;
import java.util.UUID;

import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserStatus;

public record GetCurrentUserResult(
    UUID id,
    String email,
    String firstName,
    String lastName,
    UserStatus status,
    boolean emailVerified,
    boolean marketingEmails,
    boolean platformAdmin,
    Instant createdAt,
    Instant updatedAt
) {
    public static GetCurrentUserResult from(User user) {
        return new GetCurrentUserResult(
            user.getId().value(),
            user.getEmail().value(),
            user.getFirstName(),
            user.getLastName(),
            user.getStatus(),
            user.isEmailVerified(),
            user.acceptsMarketingEmails(),
            user.isPlatformAdmin(),
            user.getCreatedAt(),
            user.getUpdatedAt()
        );
    }
}