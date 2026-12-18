package com.aiplatform.middleware.domain.tool;

import java.util.Objects;
import java.util.UUID;

public record ToolId(UUID value) {

    public ToolId {
        Objects.requireNonNull(
            value,
            "Tool id is required"
        );
    }

    public static ToolId generate() {
        return new ToolId(UUID.randomUUID());
    }
}