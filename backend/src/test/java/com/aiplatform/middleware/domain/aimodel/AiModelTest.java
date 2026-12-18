package com.aiplatform.middleware.domain.aimodel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiModelTest {

    private Instant now;
    private Instant later;

    @BeforeEach
    void setUp() {
        this.now = Instant.parse("2026-01-01T10:00:00Z");
        this.later = this.now.plusSeconds(60);
    }

    private AiModel createModel() {
        return AiModel.create(
            AiProvider.OPENAI,
            "GPT-4o",
            "gpt-4o",
            this.now
        );
    }

    @Test
    void shouldCreateActiveModel() {
        AiModel model = createModel();

        assertThat(model.getId()).isNotNull();
        assertThat(model.getProvider()).isEqualTo(AiProvider.OPENAI);
        assertThat(model.getName()).isEqualTo("GPT-4o");
        assertThat(model.getIdentifier()).isEqualTo("gpt-4o");
        assertThat(model.getStatus()).isEqualTo(AiModelStatus.ACTIVE);
        assertThat(model.isActive()).isTrue();
        assertThat(model.getCreatedAt()).isEqualTo(this.now);
        assertThat(model.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldTrimNameAndIdentifierWhenCreatingModel() {
        AiModel model = AiModel.create(
            AiProvider.OPENAI,
            " GPT-4o ",
            " gpt-4o ",
            this.now
        );

        assertThat(model.getName()).isEqualTo("GPT-4o");
        assertThat(model.getIdentifier()).isEqualTo("gpt-4o");
    }

    @Test
    void shouldRejectNullProvider() {
        assertThatNullPointerException()
            .isThrownBy(() -> AiModel.create(null, "GPT-4o", "gpt-4o", this.now))
            .withMessageContaining("provider");
    }

    @Test
    void shouldRejectNullName() {
        assertThatNullPointerException()
            .isThrownBy(() -> AiModel.create(AiProvider.OPENAI, null, "gpt-4o", this.now))
            .withMessageContaining("name");
    }

    @Test
    void shouldRejectNullIdentifier() {
        assertThatNullPointerException()
            .isThrownBy(() -> AiModel.create(AiProvider.OPENAI, "GPT-4o", null, this.now))
            .withMessageContaining("identifier");
    }

    @Test
    void shouldRejectNullNowWhenCreatingModel() {
        assertThatNullPointerException()
            .isThrownBy(() -> AiModel.create(AiProvider.OPENAI, "GPT-4o", "gpt-4o", null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void shouldRejectBlankName(String blankName) {
        assertThatThrownBy(() -> AiModel.create(AiProvider.OPENAI, blankName, "gpt-4o", this.now))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("name");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void shouldRejectBlankIdentifier(String blankIdentifier) {
        assertThatThrownBy(() -> AiModel.create(AiProvider.OPENAI, "GPT-4o", blankIdentifier, this.now))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("identifier");
    }

    @Test
    void shouldAcceptNameAndIdentifierOf255Characters() {
        String value = "a".repeat(255);

        AiModel model = AiModel.create(AiProvider.OPENAI, value, value, this.now);

        assertThat(model.getName()).hasSize(255);
        assertThat(model.getIdentifier()).hasSize(255);
    }

    @Test
    void shouldApplyMaxLengthAfterTrim() {
        String value = " " + "a".repeat(255) + " ";

        AiModel model = AiModel.create(AiProvider.OPENAI, value, value, this.now);

        assertThat(model.getName()).hasSize(255);
        assertThat(model.getIdentifier()).hasSize(255);
    }

    @Test
    void shouldRejectNameLongerThan255Characters() {
        assertThatThrownBy(() -> AiModel.create(AiProvider.OPENAI, "a".repeat(256), "gpt-4o", this.now))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("name")
            .hasMessageContaining("255");
    }

    @Test
    void shouldRejectIdentifierLongerThan255Characters() {
        assertThatThrownBy(() -> AiModel.create(AiProvider.OPENAI, "GPT-4o", "a".repeat(256), this.now))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("identifier")
            .hasMessageContaining("255");
    }

    @Test
    void shouldRenameModel() {
        AiModel model = createModel();

        model.rename(" GPT-4o mini ", this.later);

        assertThat(model.getName()).isEqualTo("GPT-4o mini");
        assertThat(model.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewNameIsIdentical() {
        AiModel model = createModel();

        model.rename("  GPT-4o  ", this.later);

        assertThat(model.getName()).isEqualTo("GPT-4o");
        assertThat(model.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectInvalidNameWhenRenaming() {
        AiModel model = createModel();

        assertThatThrownBy(() -> model.rename("   ", this.later))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(model.getName()).isEqualTo("GPT-4o");
    }

    @Test
    void shouldRejectNullNowWhenRenaming() {
        AiModel model = createModel();

        assertThatNullPointerException()
            .isThrownBy(() -> model.rename("GPT-4o mini", null));
    }

    @Test
    void shouldChangeIdentifier() {
        AiModel model = createModel();

        model.changeIdentifier(" gpt-4o-mini ", this.later);

        assertThat(model.getIdentifier()).isEqualTo("gpt-4o-mini");
        assertThat(model.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewIdentifierIsIdentical() {
        AiModel model = createModel();

        model.changeIdentifier("  gpt-4o  ", this.later);

        assertThat(model.getIdentifier()).isEqualTo("gpt-4o");
        assertThat(model.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectInvalidIdentifierWhenChangingIdentifier() {
        AiModel model = createModel();

        assertThatThrownBy(() -> model.changeIdentifier("a".repeat(256), this.later))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(model.getIdentifier()).isEqualTo("gpt-4o");
    }

    @Test
    void shouldRejectNullNowWhenChangingIdentifier() {
        AiModel model = createModel();

        assertThatNullPointerException()
            .isThrownBy(() -> model.changeIdentifier("gpt-4o-mini", null));
    }

    @Test
    void shouldChangeProvider() {
        AiModel model = createModel();

        model.changeProvider(AiProvider.OLLAMA, this.later);

        assertThat(model.getProvider()).isEqualTo(AiProvider.OLLAMA);
        assertThat(model.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenNewProviderIsIdentical() {
        AiModel model = createModel();

        model.changeProvider(AiProvider.OPENAI, this.later);

        assertThat(model.getProvider()).isEqualTo(AiProvider.OPENAI);
        assertThat(model.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullProviderWhenChangingProvider() {
        AiModel model = createModel();

        assertThatNullPointerException()
            .isThrownBy(() -> model.changeProvider(null, this.later))
            .withMessageContaining("provider");
    }

    @Test
    void shouldDeactivateModel() {
        AiModel model = createModel();

        model.deactivate(this.later);

        assertThat(model.getStatus()).isEqualTo(AiModelStatus.INACTIVE);
        assertThat(model.isActive()).isFalse();
        assertThat(model.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldNotUpdateWhenDeactivatingInactiveModel() {
        AiModel model = createModel();
        model.deactivate(this.later);

        model.deactivate(this.later.plusSeconds(60));

        assertThat(model.getStatus()).isEqualTo(AiModelStatus.INACTIVE);
        assertThat(model.getUpdatedAt()).isEqualTo(this.later);
    }

    @Test
    void shouldActivateModel() {
        AiModel model = createModel();
        model.deactivate(this.later);
        Instant activationDate = this.later.plusSeconds(60);

        model.activate(activationDate);

        assertThat(model.getStatus()).isEqualTo(AiModelStatus.ACTIVE);
        assertThat(model.isActive()).isTrue();
        assertThat(model.getUpdatedAt()).isEqualTo(activationDate);
    }

    @Test
    void shouldNotUpdateWhenActivatingActiveModel() {
        AiModel model = createModel();

        model.activate(this.later);

        assertThat(model.getStatus()).isEqualTo(AiModelStatus.ACTIVE);
        assertThat(model.getUpdatedAt()).isEqualTo(this.now);
    }

    @Test
    void shouldRejectNullNowWhenChangingStatus() {
        AiModel model = createModel();

        assertThatNullPointerException()
            .isThrownBy(() -> model.deactivate(null));
        assertThatNullPointerException()
            .isThrownBy(() -> model.activate(null));
    }
}
