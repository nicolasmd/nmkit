package com.aiplatform.middleware.domain.apiclient;

import java.util.Objects;
import java.util.UUID;

public record ApiClientId(UUID value) {

    public ApiClientId {
        Objects.requireNonNull(value);
    }

    public static ApiClientId generate() {
        return new ApiClientId(UUID.randomUUID());
    }
}