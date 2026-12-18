package com.aiplatform.middleware.domain.tool;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.domain.website.WebsiteId;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class WebsiteToolTest {

    private WebsiteId websiteId;
    private ToolId toolId;
    private ToolConfiguration configurationOverride;
    private Instant now;
    private Instant later;

    @BeforeEach
    void setUp() {
        this.websiteId = WebsiteId.generate();
        this.toolId = ToolId.generate();
        this.configurationOverride =
            ToolConfiguration.fromJson("{\"limit\":10}");
        this.now = Instant.parse("2026-01-01T10:00:00Z");
        this.later = this.now.plusSeconds(60);
    }

    private WebsiteTool createWebsiteTool() {
        return WebsiteTool.create(
            this.websiteId,
            this.toolId,
            this.configurationOverride,
            this.now
        );
    }

    private WebsiteTool createWebsiteToolWithoutOverride() {
        return WebsiteTool.create(
            this.websiteId,
            this.toolId,
            null,
            this.now
        );
    }

    @Test
    void shouldCreateActiveWebsiteTool() {
        WebsiteTool websiteTool = createWebsiteTool();

        assertThat(websiteTool.getId()).isNotNull();
        assertThat(websiteTool.getWebsiteId()).isEqualTo(this.websiteId);
        assertThat(websiteTool.getToolId()).isEqualTo(this.toolId);
        assertThat(websiteTool.getConfigurationOverride())
            .isSameAs(this.configurationOverride);
        assertThat(websiteTool.hasConfigurationOverride()).isTrue();
        assertThat(websiteTool.getStatus()).isEqualTo(ToolStatus.ACTIVE);
        assertThat(websiteTool.isActive()).isTrue();
        assertThat(websiteTool.getCreatedAt()).isEqualTo(this.now);
        assertThat(websiteTool.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldCreateWebsiteToolWithoutConfigurationOverride() {
        WebsiteTool websiteTool = createWebsiteToolWithoutOverride();

        assertThat(websiteTool.getConfigurationOverride()).isNull();
        assertThat(websiteTool.hasConfigurationOverride()).isFalse();
    }

    @Test
    void shouldConsiderEmptyConfigurationAsOverride() {
        WebsiteTool websiteTool = WebsiteTool.create(
            this.websiteId,
            this.toolId,
            ToolConfiguration.empty(),
            this.now
        );

        assertThat(websiteTool.hasConfigurationOverride()).isTrue();
    }

    @Test
    void shouldRejectNullWebsiteId() {
        assertThatNullPointerException()
            .isThrownBy(() -> WebsiteTool.create(
                null,
                this.toolId,
                this.configurationOverride,
                this.now
            ))
            .withMessageContaining("Website id");
    }

    @Test
    void shouldRejectNullToolId() {
        assertThatNullPointerException()
            .isThrownBy(() -> WebsiteTool.create(
                this.websiteId,
                null,
                this.configurationOverride,
                this.now
            ))
            .withMessageContaining("Tool id");
    }

    @Test
    void shouldRejectNullNowWhenCreatingWebsiteTool() {
        assertThatNullPointerException()
            .isThrownBy(() -> WebsiteTool.create(
                this.websiteId,
                this.toolId,
                this.configurationOverride,
                null
            ));
    }

    @Test
    void shouldChangeConfigurationOverride() {
        WebsiteTool websiteTool = createWebsiteTool();
        ToolConfiguration newConfigurationOverride =
            ToolConfiguration.fromJson("{\"limit\":20}");

        websiteTool.changeConfigurationOverride(
            newConfigurationOverride,
            this.later
        );

        assertThat(websiteTool.getConfigurationOverride())
            .isSameAs(newConfigurationOverride);
        assertThat(websiteTool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldAddConfigurationOverrideWhenNoneExists() {
        WebsiteTool websiteTool = createWebsiteToolWithoutOverride();

        websiteTool.changeConfigurationOverride(
            this.configurationOverride,
            this.later
        );

        assertThat(websiteTool.getConfigurationOverride())
            .isSameAs(this.configurationOverride);
        assertThat(websiteTool.hasConfigurationOverride()).isTrue();
        assertThat(websiteTool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewConfigurationOverrideIsIdentical() {
        WebsiteTool websiteTool = createWebsiteTool();

        websiteTool.changeConfigurationOverride(
            ToolConfiguration.fromJson("{\"limit\":10}"),
            this.later
        );

        assertThat(websiteTool.getConfigurationOverride().getJson())
            .isEqualTo("{\"limit\":10}");
        assertThat(websiteTool.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullConfigurationOverrideWhenChangingIt() {
        WebsiteTool websiteTool = createWebsiteTool();

        assertThatNullPointerException()
            .isThrownBy(() -> websiteTool.changeConfigurationOverride(
                null,
                this.later
            ))
            .withMessageContaining("Configuration override");
        assertThat(websiteTool.getConfigurationOverride())
            .isSameAs(this.configurationOverride);
    }

    @Test
    void shouldRemoveConfigurationOverride() {
        WebsiteTool websiteTool = createWebsiteTool();

        websiteTool.removeConfigurationOverride(this.later);

        assertThat(websiteTool.getConfigurationOverride()).isNull();
        assertThat(websiteTool.hasConfigurationOverride()).isFalse();
        assertThat(websiteTool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenRemovingMissingConfigurationOverride() {
        WebsiteTool websiteTool = createWebsiteToolWithoutOverride();

        websiteTool.removeConfigurationOverride(this.later);

        assertThat(websiteTool.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldDeactivateWebsiteTool() {
        WebsiteTool websiteTool = createWebsiteTool();

        websiteTool.deactivate(this.later);

        assertThat(websiteTool.getStatus()).isEqualTo(ToolStatus.INACTIVE);
        assertThat(websiteTool.isActive()).isFalse();
        assertThat(websiteTool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenDeactivatingInactiveWebsiteTool() {
        WebsiteTool websiteTool = createWebsiteTool();
        websiteTool.deactivate(this.later);

        websiteTool.deactivate(this.later.plusSeconds(60));

        assertThat(websiteTool.getStatus()).isEqualTo(ToolStatus.INACTIVE);
        assertThat(websiteTool.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldActivateWebsiteTool() {
        WebsiteTool websiteTool = createWebsiteTool();
        websiteTool.deactivate(this.later);
        Instant activationDate = this.later.plusSeconds(60);

        websiteTool.activate(activationDate);

        assertThat(websiteTool.getStatus()).isEqualTo(ToolStatus.ACTIVE);
        assertThat(websiteTool.isActive()).isTrue();
        assertThat(websiteTool.getUpdatedAt()).isEqualTo(activationDate);
    }

    @Test
    void shouldNotUpdateWhenActivatingActiveWebsiteTool() {
        WebsiteTool websiteTool = createWebsiteTool();

        websiteTool.activate(this.later);

        assertThat(websiteTool.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullNowWhenModifyingWebsiteTool() {
        WebsiteTool websiteTool = createWebsiteTool();

        assertThatNullPointerException()
            .isThrownBy(() -> websiteTool.changeConfigurationOverride(
                ToolConfiguration.empty(),
                null
            ));
        assertThatNullPointerException()
            .isThrownBy(() -> websiteTool.removeConfigurationOverride(null));
        assertThatNullPointerException()
            .isThrownBy(() -> websiteTool.activate(null));
        assertThatNullPointerException()
            .isThrownBy(() -> websiteTool.deactivate(null));
    }
}
