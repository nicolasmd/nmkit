package com.aiplatform.middleware.domain.tool;

import java.time.Instant;
import java.util.Objects;

import com.aiplatform.middleware.domain.website.WebsiteId;

public final class WebsiteTool {

    private final WebsiteToolId id;
    private final WebsiteId websiteId;
    private final ToolId toolId;
    private ToolStatus status;
    private ToolConfiguration configurationOverride;
    private final Instant createdAt;
    private Instant updatedAt;

    private WebsiteTool(
        WebsiteToolId id,
        WebsiteId websiteId,
        ToolId toolId,
        ToolStatus status,
        ToolConfiguration configurationOverride,
        Instant createdAt,
        Instant updatedAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.websiteId = Objects.requireNonNull(
            websiteId,
            "Website id is required"
        );
        this.toolId = Objects.requireNonNull(
            toolId,
            "Tool id is required"
        );
        this.status = Objects.requireNonNull(status);
        this.configurationOverride = configurationOverride;
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = Objects.requireNonNull(updatedAt);
    }

    public static WebsiteTool create(
        WebsiteId websiteId,
        ToolId toolId,
        ToolConfiguration configurationOverride,
        Instant now
    ) {
        return new WebsiteTool(
            WebsiteToolId.generate(),
            websiteId,
            toolId,
            ToolStatus.ACTIVE,
            configurationOverride,
            now,
            now
        );
    }

    public void changeConfigurationOverride(
        ToolConfiguration newConfigurationOverride,
        Instant now
    ) {
        Objects.requireNonNull(
            newConfigurationOverride,
            "Configuration override is required"
        );
        Objects.requireNonNull(now);

        if (this.configurationOverride != null
                && this.configurationOverride.getJson()
                    .equals(newConfigurationOverride.getJson())) {
            return;
        }

        this.configurationOverride = newConfigurationOverride;
        this.updatedAt = now;
    }

    public void removeConfigurationOverride(Instant now) {
        Objects.requireNonNull(now);

        if (this.configurationOverride == null) {
            return;
        }

        this.configurationOverride = null;
        this.updatedAt = now;
    }

    public void activate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == ToolStatus.ACTIVE) {
            return;
        }

        this.status = ToolStatus.ACTIVE;
        this.updatedAt = now;
    }

    public void deactivate(Instant now) {
        Objects.requireNonNull(now);

        if (this.status == ToolStatus.INACTIVE) {
            return;
        }

        this.status = ToolStatus.INACTIVE;
        this.updatedAt = now;
    }

    public WebsiteToolId getId() {
        return this.id;
    }

    public WebsiteId getWebsiteId() {
        return this.websiteId;
    }

    public ToolId getToolId() {
        return this.toolId;
    }

    public ToolStatus getStatus() {
        return this.status;
    }

    public ToolConfiguration getConfigurationOverride() {
        return this.configurationOverride;
    }

    public Instant getCreatedAt() {
        return this.createdAt;
    }

    public Instant getUpdatedAt() {
        return this.updatedAt;
    }

    public boolean isActive() {
        return this.status == ToolStatus.ACTIVE;
    }

    public boolean hasConfigurationOverride() {
        return this.configurationOverride != null;
    }
}
