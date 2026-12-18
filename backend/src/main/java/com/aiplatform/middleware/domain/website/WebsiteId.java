package com.aiplatform.middleware.domain.website;

import java.util.Objects;
import java.util.UUID;

public record WebsiteId(UUID value) {

    public WebsiteId {
        Objects.requireNonNull(
            value,
            "Website id is required"
        );
    }

    public static WebsiteId generate() {
        return new WebsiteId(UUID.randomUUID());
    }
}