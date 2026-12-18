package com.aiplatform.middleware.application.port.in.user;

/** The unsubscribe link is malformed or its signature does not match. */
public class InvalidUnsubscribeTokenException extends RuntimeException {

    public InvalidUnsubscribeTokenException() {
        super("Invalid unsubscribe token");
    }
}
