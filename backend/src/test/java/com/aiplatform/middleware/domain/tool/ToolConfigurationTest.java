package com.aiplatform.middleware.domain.tool;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ToolConfigurationTest {

    @Test
    void shouldCreateEmptyConfiguration() {
        ToolConfiguration configuration = ToolConfiguration.empty();

        assertThat(configuration.getJson()).isEqualTo("{}");
        assertThat(configuration.isEmpty()).isTrue();
    }

    @Test
    void shouldCreateConfigurationFromJson() {
        ToolConfiguration configuration =
            ToolConfiguration.fromJson("{\"limit\":10}");

        assertThat(configuration.getJson()).isEqualTo("{\"limit\":10}");
        assertThat(configuration.isEmpty()).isFalse();
    }

    @Test
    void shouldConsiderEmptyJsonObjectAsEmpty() {
        ToolConfiguration configuration = ToolConfiguration.fromJson("{}");

        assertThat(configuration.isEmpty()).isTrue();
    }

    @Test
    void shouldKeepJsonUnchanged() {
        String json = "{\n  \"limit\": 10\n}";

        ToolConfiguration configuration = ToolConfiguration.fromJson(json);

        assertThat(configuration.getJson()).isEqualTo(json);
    }

    @Test
    void shouldNotValidateJsonSyntax() {
        ToolConfiguration configuration = ToolConfiguration.fromJson("abc");

        assertThat(configuration.getJson()).isEqualTo("abc");
    }

    @Test
    void shouldRejectNullJson() {
        assertThatNullPointerException()
            .isThrownBy(() -> ToolConfiguration.fromJson(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\n\t"})
    void shouldRejectBlankJson(String blankJson) {
        assertThatThrownBy(() -> ToolConfiguration.fromJson(blankJson))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("blank");
    }
}
