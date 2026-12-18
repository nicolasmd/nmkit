package com.aiplatform.middleware.application.port.in.user.changepassword;

import com.aiplatform.middleware.domain.user.UserId;

public record ChangePasswordCommand (
    UserId userId,
    String currentPassword,
    String newPassword
) {

    /** Never print the passwords (logs, exception messages...). */
    @Override
    public String toString() {
        return "ChangePasswordCommand[userId=" + userId + ", currentPassword=****, newPassword=****]";
    }
}
