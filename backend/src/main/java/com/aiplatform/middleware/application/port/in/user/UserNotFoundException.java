package com.aiplatform.middleware.application.port.in.user;

import com.aiplatform.middleware.domain.user.UserId;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(UserId userId) {
        super("User Id not found: " + userId.value());
    }
}
