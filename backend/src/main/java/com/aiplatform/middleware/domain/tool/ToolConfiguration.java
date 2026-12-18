package com.aiplatform.middleware.domain.tool;

import java.util.Objects;

public final class ToolConfiguration {

    private final String json;

    private ToolConfiguration(String json) {
        this.json = json;
    }

    public static ToolConfiguration empty() {
        return new ToolConfiguration("{}");
    }

    public static ToolConfiguration fromJson(String json) {
        Objects.requireNonNull(json);

        if (json.isBlank()) {
            throw new IllegalArgumentException(
                "Configuration JSON cannot be blank"
            );
        }

        return new ToolConfiguration(json);
    }

    public String getJson() {
        return this.json;
    }

    public boolean isEmpty() {
        return "{}".equals(this.json);
    }
}