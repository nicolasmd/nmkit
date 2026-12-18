package com.aiplatform.middleware.domain.agent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.aiplatform.middleware.domain.aimodel.AiModelId;
import com.aiplatform.middleware.domain.website.WebsiteId;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgentConfigurationTest {

    private WebsiteId websiteId;
    private AiModelId aiModelId;
    private AgentUrl agentUrl;
    private Instant now;
    private Instant later;

    @BeforeEach
    void setUp() {
        this.websiteId = WebsiteId.generate();
        this.aiModelId = AiModelId.generate();
        this.agentUrl = new AgentUrl("https://agent.acme.com/chat");
        this.now = Instant.parse("2026-01-01T10:00:00Z");
        this.later = this.now.plusSeconds(60);
    }

    private AgentConfiguration createAgent() {
        return AgentConfiguration.create(
            this.websiteId,
            this.aiModelId,
            "Support",
            this.agentUrl,
            "Tu es un assistant.",
            this.now
        );
    }

    @Test
    void shouldCreateActiveAgent() {
        AgentConfiguration agent = createAgent();

        assertThat(agent.getId()).isNotNull();
        assertThat(agent.getWebsiteId()).isEqualTo(this.websiteId);
        assertThat(agent.getAiModelId()).isEqualTo(this.aiModelId);
        assertThat(agent.getName()).isEqualTo("Support");
        assertThat(agent.getAgentUrl()).isEqualTo(this.agentUrl);
        assertThat(agent.getSystemPrompt()).isEqualTo("Tu es un assistant.");
        assertThat(agent.getStatus())
            .isEqualTo(AgentConfigurationStatus.ACTIVE);
        assertThat(agent.isActive()).isTrue();
        assertThat(agent.getCreatedAt()).isEqualTo(this.now);
        assertThat(agent.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldTrimNameWhenCreatingAgent() {
        AgentConfiguration agent = AgentConfiguration.create(
            this.websiteId,
            this.aiModelId,
            " Support ",
            this.agentUrl,
            null,
            this.now
        );

        assertThat(agent.getName()).isEqualTo("Support");
    }

    @Test
    void shouldAcceptNullSystemPrompt() {
        AgentConfiguration agent = AgentConfiguration.create(
            this.websiteId,
            this.aiModelId,
            "Support",
            this.agentUrl,
            null,
            this.now
        );

        assertThat(agent.getSystemPrompt()).isNull();
    }

    @Test
    void shouldKeepSystemPromptUnchanged() {
        String systemPrompt = "  Tu es un assistant.\n";

        AgentConfiguration agent = AgentConfiguration.create(
            this.websiteId,
            this.aiModelId,
            "Support",
            this.agentUrl,
            systemPrompt,
            this.now
        );

        assertThat(agent.getSystemPrompt()).isEqualTo(systemPrompt);
    }

    @Test
    void shouldRejectNullWebsiteId() {
        assertThatNullPointerException()
            .isThrownBy(() -> AgentConfiguration.create(
                null,
                this.aiModelId,
                "Support",
                this.agentUrl,
                null,
                this.now
            ))
            .withMessageContaining("website");
    }

    @Test
    void shouldRejectNullAiModelId() {
        assertThatNullPointerException()
            .isThrownBy(() -> AgentConfiguration.create(
                this.websiteId,
                null,
                "Support",
                this.agentUrl,
                null,
                this.now
            ))
            .withMessageContaining("AI model");
    }

    @Test
    void shouldRejectNullName() {
        assertThatNullPointerException()
            .isThrownBy(() -> AgentConfiguration.create(
                this.websiteId,
                this.aiModelId,
                null,
                this.agentUrl,
                null,
                this.now
            ))
            .withMessageContaining("name");
    }

    @Test
    void shouldRejectNullAgentUrl() {
        assertThatNullPointerException()
            .isThrownBy(() -> AgentConfiguration.create(
                this.websiteId,
                this.aiModelId,
                "Support",
                null,
                null,
                this.now
            ))
            .withMessageContaining("URL");
    }

    @Test
    void shouldRejectNullNowWhenCreatingAgent() {
        assertThatNullPointerException()
            .isThrownBy(() -> AgentConfiguration.create(
                this.websiteId,
                this.aiModelId,
                "Support",
                this.agentUrl,
                null,
                null
            ));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void shouldRejectBlankName(String blankName) {
        assertThatThrownBy(() -> AgentConfiguration.create(
                this.websiteId,
                this.aiModelId,
                blankName,
                this.agentUrl,
                null,
                this.now
            ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("blank");
    }

    @Test
    void shouldAcceptNameOf255Characters() {
        AgentConfiguration agent = AgentConfiguration.create(
            this.websiteId,
            this.aiModelId,
            "a".repeat(255),
            this.agentUrl,
            null,
            this.now
        );

        assertThat(agent.getName()).hasSize(255);
    }

    @Test
    void shouldRejectNameLongerThan255Characters() {
        assertThatThrownBy(() -> AgentConfiguration.create(
                this.websiteId,
                this.aiModelId,
                "a".repeat(256),
                this.agentUrl,
                null,
                this.now
            ))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("255");
    }

    @Test
    void shouldRenameAgent() {
        AgentConfiguration agent = createAgent();

        agent.rename(" Ventes ", this.later);

        assertThat(agent.getName()).isEqualTo("Ventes");
        assertThat(agent.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewNameIsIdentical() {
        AgentConfiguration agent = createAgent();

        agent.rename("  Support  ", this.later);

        assertThat(agent.getName()).isEqualTo("Support");
        assertThat(agent.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectInvalidNameWhenRenaming() {
        AgentConfiguration agent = createAgent();

        assertThatThrownBy(() -> agent.rename("   ", this.later))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(agent.getName()).isEqualTo("Support");
    }

    @Test
    void shouldChangeAiModel() {
        AgentConfiguration agent = createAgent();
        AiModelId newAiModelId = AiModelId.generate();

        agent.changeAiModel(newAiModelId, this.later);

        assertThat(agent.getAiModelId()).isEqualTo(newAiModelId);
        assertThat(agent.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewAiModelIsIdentical() {
        AgentConfiguration agent = createAgent();

        agent.changeAiModel(
            new AiModelId(this.aiModelId.value()),
            this.later
        );

        assertThat(agent.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullAiModelWhenChangingAiModel() {
        AgentConfiguration agent = createAgent();

        assertThatNullPointerException()
            .isThrownBy(() -> agent.changeAiModel(null, this.later))
            .withMessageContaining("AI model");
    }

    @Test
    void shouldChangeAgentUrl() {
        AgentConfiguration agent = createAgent();
        AgentUrl newAgentUrl = new AgentUrl("https://agent.acme.com/v2/chat");

        agent.changeAgentUrl(newAgentUrl, this.later);

        assertThat(agent.getAgentUrl()).isEqualTo(newAgentUrl);
        assertThat(agent.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewAgentUrlIsIdentical() {
        AgentConfiguration agent = createAgent();

        agent.changeAgentUrl(
            new AgentUrl("HTTPS://Agent.acme.com/chat"),
            this.later
        );

        assertThat(agent.getAgentUrl()).isEqualTo(this.agentUrl);
        assertThat(agent.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullAgentUrlWhenChangingAgentUrl() {
        AgentConfiguration agent = createAgent();

        assertThatNullPointerException()
            .isThrownBy(() -> agent.changeAgentUrl(null, this.later))
            .withMessageContaining("URL");
    }

    @Test
    void shouldChangeSystemPrompt() {
        AgentConfiguration agent = createAgent();

        agent.changeSystemPrompt("Tu es un vendeur.", this.later);

        assertThat(agent.getSystemPrompt()).isEqualTo("Tu es un vendeur.");
        assertThat(agent.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldRemoveSystemPrompt() {
        AgentConfiguration agent = createAgent();

        agent.changeSystemPrompt(null, this.later);

        assertThat(agent.getSystemPrompt()).isNull();
        assertThat(agent.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldAcceptEmptySystemPrompt() {
        AgentConfiguration agent = createAgent();

        agent.changeSystemPrompt("", this.later);

        assertThat(agent.getSystemPrompt()).isEmpty();
        assertThat(agent.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewSystemPromptIsIdentical() {
        AgentConfiguration agent = createAgent();

        agent.changeSystemPrompt("Tu es un assistant.", this.later);

        assertThat(agent.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldNotUpdateWhenSystemPromptStaysNull() {
        AgentConfiguration agent = AgentConfiguration.create(
            this.websiteId,
            this.aiModelId,
            "Support",
            this.agentUrl,
            null,
            this.now
        );

        agent.changeSystemPrompt(null, this.later);

        assertThat(agent.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldDeactivateAgent() {
        AgentConfiguration agent = createAgent();

        agent.deactivate(this.later);

        assertThat(agent.getStatus())
            .isEqualTo(AgentConfigurationStatus.INACTIVE);
        assertThat(agent.isActive()).isFalse();
        assertThat(agent.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenDeactivatingInactiveAgent() {
        AgentConfiguration agent = createAgent();
        agent.deactivate(this.later);

        agent.deactivate(this.later.plusSeconds(60));

        assertThat(agent.getStatus())
            .isEqualTo(AgentConfigurationStatus.INACTIVE);
        assertThat(agent.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldActivateAgent() {
        AgentConfiguration agent = createAgent();
        agent.deactivate(this.later);
        Instant activationDate = this.later.plusSeconds(60);

        agent.activate(activationDate);

        assertThat(agent.getStatus())
            .isEqualTo(AgentConfigurationStatus.ACTIVE);
        assertThat(agent.isActive()).isTrue();
        assertThat(agent.getUpdatedAt()).isEqualTo(activationDate);
    }

    @Test
    void shouldNotUpdateWhenActivatingActiveAgent() {
        AgentConfiguration agent = createAgent();

        agent.activate(this.later);

        assertThat(agent.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullNowWhenModifyingAgent() {
        AgentConfiguration agent = createAgent();

        assertThatNullPointerException()
            .isThrownBy(() -> agent.rename("Ventes", null));
        assertThatNullPointerException()
            .isThrownBy(() -> agent.changeAiModel(AiModelId.generate(), null));
        assertThatNullPointerException()
            .isThrownBy(() -> agent.changeAgentUrl(this.agentUrl, null));
        assertThatNullPointerException()
            .isThrownBy(() -> agent.changeSystemPrompt(null, null));
        assertThatNullPointerException()
            .isThrownBy(() -> agent.activate(null));
        assertThatNullPointerException()
            .isThrownBy(() -> agent.deactivate(null));
    }
}
