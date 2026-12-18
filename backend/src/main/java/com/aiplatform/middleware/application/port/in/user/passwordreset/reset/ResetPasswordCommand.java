package com.aiplatform.middleware.application.port.in.user.passwordreset.reset;

import java.util.Objects;

/**
 * @param token       raw token received in the password reset email
 * @param newPassword password chosen by the user
 */
public record ResetPasswordCommand(String token, String newPassword) {

    public ResetPasswordCommand {
        Objects.requireNonNull(token);
    }

    /** Never logs the token or the password. */
    @Override
    public String toString() {
        return "ResetPasswordCommand[token=***, newPassword=****]";
    }
}
