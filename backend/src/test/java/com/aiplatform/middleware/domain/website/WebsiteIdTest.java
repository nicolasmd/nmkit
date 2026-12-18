package com.aiplatform.middleware.domain.website;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class WebsiteIdTest {
        @Test 
    void shouldGenerateWebsiteId() {
        WebsiteId websiteId = WebsiteId.generate();
        assertThat(websiteId.value()).isNotNull();
    }

    @Test 
    void shouldRejectNullId() {
        assertThatNullPointerException()
            .isThrownBy(() -> new WebsiteId(null));
    }

    @Test 
    void shouldAcceptValidUuid() {
        UUID uuid = UUID.randomUUID();
        WebsiteId websiteId = new WebsiteId(uuid);

        assertThat(websiteId.value())
            .isEqualTo(uuid);
    }
}
