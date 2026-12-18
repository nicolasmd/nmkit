package com.aiplatform.middleware.application.port.in.user.passwordreset.request;

import java.util.Objects;

/** @param email address typed on the "forgotten password" page, as is */
public record RequestPasswordResetCommand(String email) {

    public RequestPasswordResetCommand {
        Objects.requireNonNull(email);
    }
}
