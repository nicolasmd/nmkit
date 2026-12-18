package com.aiplatform.middleware.domain.tool;

import java.util.Objects;
import java.util.UUID;

public record WebsiteToolId(UUID value) {

    public WebsiteToolId {
        Objects.requireNonNull(
            value,
            "Website tool id is required"
        );
    }

    public static WebsiteToolId generate() {
        return new WebsiteToolId(UUID.randomUUID());
    }
}