package com.aiplatform.middleware.domain.agent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AgentUrlTest {

    @Test
    void shouldSaveValidUrl() {
        AgentUrl url = new AgentUrl("https://agent.example.com");

        assertThat(url.value())
            .isEqualTo("https://agent.example.com");
    }

    @Test
    void shouldAcceptUrlWithTrailingSlash() {
        AgentUrl url = new AgentUrl("https://agent.example.com/");

        assertThat(url.value())
            .isEqualTo("https://agent.example.com/");
    }

    @Test
    void shouldAcceptUrlWithPath() {
        AgentUrl url = new AgentUrl("https://agent.example.com/api/v1/chat");

        assertThat(url.value())
            .isEqualTo("https://agent.example.com/api/v1/chat");
    }

    @Test
    void shouldAcceptUrlWithPort() {
        AgentUrl url = new AgentUrl("https://agent.example.com:8443/chat");

        assertThat(url.value())
            .isEqualTo("https://agent.example.com:8443/chat");
    }

    @Test
    void shouldTrimUrl() {
        AgentUrl url = new AgentUrl(" https://agent.example.com/chat ");

        assertThat(url.value())
            .isEqualTo("https://agent.example.com/chat");
    }

    @Test
    void shouldNormalizeSchemeAndHostToLowerCase() {
        AgentUrl url = new AgentUrl("HTTPS://Agent.EXAMPLE.com/chat");

        assertThat(url.value())
            .isEqualTo("https://agent.example.com/chat");
    }

    @Test
    void shouldKeepPathCase() {
        AgentUrl url = new AgentUrl("https://agent.example.com/Api/ChatBot");

        assertThat(url.value())
            .isEqualTo("https://agent.example.com/Api/ChatBot");
    }

    @Test
    void shouldConsiderUrlsWithSameNormalizedValueAsEqual() {
        assertThat(new AgentUrl("HTTPS://Agent.example.com/chat"))
            .isEqualTo(new AgentUrl("https://agent.example.com/chat"));
    }

    @Test
    void shouldRejectNullUrl() {
        assertThatNullPointerException()
            .isThrownBy(() -> new AgentUrl(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "   ",
        "agent.example.com",
        "http://agent.example.com",
        "ftp://agent.example.com",
        "https://",
        "https://exa mple.com",
        "https://agent.example.com/my path",
        "https://agent.example.com/chat?q=1",
        "https://agent.example.com/chat#anchor",
        "https://user@agent.example.com"
    })
    void shouldRejectInvalidUrl(String value) {
        assertThatThrownBy(() -> new AgentUrl(value))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid");
    }
}
