package com.aiplatform.middleware.domain.user;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailTest {
    
    @Test 
    void shouldSaveValidEmail() {
        Email email = new Email("john@acme.com");

        assertThat(email.value())
            .isEqualTo("john@acme.com");
    }

    @Test
    void shouldRejectNullEmail() {
        assertThatNullPointerException()
            .isThrownBy(() -> new Email(null));
    }

    @Test
    void shouldRejectInvalidEmail() {
        assertThatThrownBy(() -> new Email("invalid@email"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid");
    }

    @Test 
    void shouldTrimEmailWhenCreatingEmail() {
        Email email = new Email(" john@acme.com ");
        
        assertThat(email.value())
            .isEqualTo("john@acme.com");
    }

    @Test
    void shouldNormalizeEmailToLowerCase() {
        Email email = new Email("John@ACME.COM");

        assertThat(email.value())
            .isEqualTo("john@acme.com");
    }
}
