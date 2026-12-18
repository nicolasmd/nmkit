package com.aiplatform.middleware.application.port.in.user.update;

import com.aiplatform.middleware.domain.user.UserId;

public record UpdateUserCommand (
    UserId userId,
    String firstName,
    String lastName
) {
}
