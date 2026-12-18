package com.aiplatform.middleware.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RawPasswordTest {

    @Test
    void shouldAcceptPasswordWithTwelveCharacters() {
        RawPassword password = new RawPassword("ABC123456789");

        assertThat(password.value()).isEqualTo("ABC123456789");
    }

    @Test
    void shouldRejectPasswordShorterThanTwelveCharacters() {
        assertThatThrownBy(() -> new RawPassword("ABC12345678"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("12");
    }

    @Test
    void shouldRejectNullPassword() {
        assertThatThrownBy(() -> new RawPassword(null))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldNotExposeValueInToString() {
        RawPassword password = new RawPassword("ABC123456789");

        assertThat(password.toString()).doesNotContain("ABC123456789");
    }
}
