package com.aiplatform.middleware.domain.aimodel;

import java.util.Objects;
import java.util.UUID;

public record AiModelId(UUID value) {

    public AiModelId {
        Objects.requireNonNull(
            value,
            "AI model id is required"
        );
    }

    public static AiModelId generate() {
        return new AiModelId(UUID.randomUUID());
    }
}