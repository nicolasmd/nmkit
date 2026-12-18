package com.aiplatform.middleware.domain.agent;

import java.util.Objects;
import java.util.UUID;

public record AgentConfigurationId(UUID value) {

    public AgentConfigurationId {
        Objects.requireNonNull(
            value,
            "Agent configuration id is required"
        );
    }

    public static AgentConfigurationId generate() {
        return new AgentConfigurationId(UUID.randomUUID());
    }
}