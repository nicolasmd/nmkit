package com.aiplatform.middleware.application.port.out.user;

/** Generates unguessable one-time tokens (email links). */
public interface SecureTokenGenerator {

    /** @return a URL-safe random token */
    String generate();
}
