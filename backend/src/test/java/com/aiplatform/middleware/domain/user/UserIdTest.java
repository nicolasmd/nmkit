package com.aiplatform.middleware.domain.user;

import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class UserIdTest {
    
    @Test 
    void shouldGenerateUserId() {
        UserId userId = UserId.generate();
        assertThat(userId.value()).isNotNull();
    }

    @Test 
    void shouldRejectNullId() {
        assertThatNullPointerException()
            .isThrownBy(() -> new UserId(null));
    }

    @Test 
    void shouldAcceptValidUuid() {
        UUID uuid = UUID.randomUUID();
        UserId userId = new UserId(uuid);

        assertThat(userId.value())
            .isEqualTo(uuid);
    }

}
