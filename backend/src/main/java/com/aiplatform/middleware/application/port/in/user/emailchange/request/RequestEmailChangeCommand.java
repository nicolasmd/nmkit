package com.aiplatform.middleware.application.port.in.user.emailchange.request;

import java.util.Objects;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * @param userId          logged-in user
 * @param newEmail        requested address, as typed
 * @param currentPassword current password, required to change the address
 */
public record RequestEmailChangeCommand(UserId userId, String newEmail, String currentPassword) {

    public RequestEmailChangeCommand {
        Objects.requireNonNull(userId);
        Objects.requireNonNull(newEmail);
    }

    /** Never logs the password. */
    @Override
    public String toString() {
        return "RequestEmailChangeCommand[userId=" + userId + ", newEmail=" + newEmail + ", currentPassword=****]";
    }
}
