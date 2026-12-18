package com.aiplatform.middleware.domain.agent;

import java.time.Instant;
import java.util.Objects;

import com.aiplatform.middleware.domain.aimodel.AiModelId;
import com.aiplatform.middleware.domain.website.WebsiteId;

public final class AgentConfiguration {

    private static final int NAME_MAX_LENGTH = 255;

    private final AgentConfigurationId id;
    private final WebsiteId websiteId;
    private AiModelId aiModelId;
    private String name;
    private AgentUrl agentUrl;
    private String systemPrompt;
    private AgentConfigurationStatus status;
    private final Instant createdAt;
    private Instant updatedAt;

    private AgentConfiguration(
        AgentConfigurationId id,
        WebsiteId websiteId,
        AiModelId aiModelId,
        String name,
        AgentUrl agentUrl,
        String systemPrompt,
        AgentConfigurationStatus status,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.websiteId = Objects.requireNonNull(
            websiteId,
            "Agent website is required"
        );
        this.aiModelId = validateAiModelId(aiModelId);
        this.name = validateName(name);
        this.agentUrl = validateAgentUrl(agentUrl);
        this.systemPrompt = systemPrompt;
        this.status = Objects.requireNonNull(status);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static AgentConfiguration create(
        WebsiteId websiteId,
        AiModelId aiModelId,
        String name,
        AgentUrl agentUrl,
        String systemPrompt,
        Instant now
    ) {
        return new AgentConfiguration(
            AgentConfigurationId.generate(),
            websiteId,
            aiModelId,
            name,
            agentUrl,
            systemPrompt,
            AgentConfigurationStatus.ACTIVE,
            now,
            now
        );
    }

    public void rename(String newName, Instant now) {
        Objects.requireNonNull(now);

        String validatedName = validateName(newName);

        if (this.name.equals(validatedName)) {
            return;
        }

        this.name = validatedName;
        this.updatedAt = now;
    }

    public void changeAiModel(AiModelId newAiModelId, Instant now) {
        Objects.requireNonNull(now);

        AiModelId validatedAiModelId = validateAiModelId(newAiModelId);

        if (this.aiModelId.equals(validatedAiModelId)) {
            return;
        }

        this.aiModelId = validatedAiModelId;
        this.updatedAt = now;
    }

    public void changeAgentUrl(AgentUrl newAgentUrl, Instant now) {
        Objects.requireNonNull(now);

        AgentUrl validatedAgentUrl = validateAgentUrl(newAgentUrl);

        if (this.agentUrl.equals(validatedAgentUrl)) {
            return;
        }

        this.agentUrl = validatedAgentUrl;
        this.updatedAt = now;
    }

    public void changeSystemPrompt(String newSystemPrompt, Instant now) {
        Objects.requireNonNull(now);

        if (Objects.equals(this.systemPrompt, newSystemPrompt)) {
            return;
        }

        this.systemPrompt = newSystemPrompt;
        this.updatedAt = now;
    }

    public void activate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == AgentConfigurationStatus.ACTIVE) {
            return;
        }

        this.status = AgentConfigurationStatus.ACTIVE;
        this.updatedAt = now;
    }

    public void deactivate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == AgentConfigurationStatus.INACTIVE) {
            return;
        }

        this.status = AgentConfigurationStatus.INACTIVE;
        this.updatedAt = now;
    }

    public AgentConfigurationId getId() {
        return this.id;
    }

    public WebsiteId getWebsiteId() {
        return this.websiteId;
    }

    public AiModelId getAiModelId() {
        return this.aiModelId;
    }

    public String getName() {
        return this.name;
    }

    public AgentUrl getAgentUrl() {
        return this.agentUrl;
    }

    public String getSystemPrompt() {
        return this.systemPrompt;
    }

    public AgentConfigurationStatus getStatus() {
        return this.status;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }

    public boolean isActive() {
        return this.status == AgentConfigurationStatus.ACTIVE;
    }

    private static AiModelId validateAiModelId(AiModelId aiModelId) {
        return Objects.requireNonNull(
            aiModelId,
            "Agent AI model is required"
        );
    }

    private static AgentUrl validateAgentUrl(AgentUrl agentUrl) {
        return Objects.requireNonNull(
            agentUrl,
            "Agent URL is required"
        );
    }

    private static String validateName(String name) {
        Objects.requireNonNull(name, "Agent name is required");

        String normalizedName = name.trim();

        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException(
                "Agent name cannot be blank"
            );
        }

        if (normalizedName.length() > NAME_MAX_LENGTH) {
            throw new IllegalArgumentException(
                "Agent name cannot exceed "
                    + NAME_MAX_LENGTH + " characters"
            );
        }

        return normalizedName;
    }
}
