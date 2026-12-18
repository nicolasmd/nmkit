package com.aiplatform.middleware.domain.website;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebsiteUrlTest {

    @Test
    void shouldSaveValidUrl() {
        WebsiteUrl url = new WebsiteUrl("https://example.com");

        assertThat(url.value())
            .isEqualTo("https://example.com");
    }

    @Test
    void shouldAcceptUrlWithTrailingSlash() {
        WebsiteUrl url = new WebsiteUrl("https://example.com/");

        assertThat(url.value())
            .isEqualTo("https://example.com/");
    }

    @Test
    void shouldAcceptUrlWithPort() {
        WebsiteUrl url = new WebsiteUrl("https://shop.example.fr:8443");

        assertThat(url.value())
            .isEqualTo("https://shop.example.fr:8443");
    }

    @Test
    void shouldTrimUrl() {
        WebsiteUrl url = new WebsiteUrl(" https://example.com ");

        assertThat(url.value())
            .isEqualTo("https://example.com");
    }

    @Test
    void shouldNormalizeUrlToLowerCase() {
        WebsiteUrl url = new WebsiteUrl("HTTPS://Example.COM/");

        assertThat(url.value())
            .isEqualTo("https://example.com/");
    }

    @Test
    void shouldRejectNullUrl() {
        assertThatNullPointerException()
            .isThrownBy(() -> new WebsiteUrl(null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "",
        "   ",
        "example.com",
        "http://example.com",
        "ftp://example.com",
        "https://",
        "https://exa mple.com",
        "https://example.com/path",
        "https://example.com/?q=1",
        "https://example.com/#anchor",
        "https://user@example.com"
    })
    void shouldRejectInvalidUrl(String value) {
        assertThatThrownBy(() -> new WebsiteUrl(value))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid");
    }
}
