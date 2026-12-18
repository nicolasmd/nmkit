package com.aiplatform.middleware.application.port.in.user.emailchange.confirm;

import java.util.Objects;

/** @param token raw token received at the new address */
public record ConfirmEmailChangeCommand(String token) {

    public ConfirmEmailChangeCommand {
        Objects.requireNonNull(token);
    }

    /** Never logs the token. */
    @Override
    public String toString() {
        return "ConfirmEmailChangeCommand[token=***]";
    }
}
