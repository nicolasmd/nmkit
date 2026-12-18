package com.aiplatform.middleware.application.port.in.user.unsubscribe;

import java.util.Objects;

/** @param token the signed token of the unsubscribe link */
public record UnsubscribeFromMarketingEmailsCommand(String token) {

    public UnsubscribeFromMarketingEmailsCommand {
        Objects.requireNonNull(token, "Token is required");
    }

    @Override
    public String toString() {
        return "UnsubscribeFromMarketingEmailsCommand[token=***]";
    }
}
