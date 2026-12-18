package com.aiplatform.middleware.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.domain.shared.SecretTokens;

class PasswordResetTokenTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final Duration VALIDITY = Duration.ofHours(1);
    private final UserId userId = UserId.generate();

    @Test
    void shouldStoreOnlyTheHashOfTheRawToken() {
        PasswordResetToken token = PasswordResetToken.issue(userId, "raw-token", NOW, VALIDITY);

        assertThat(token.getTokenHash()).isEqualTo(SecretTokens.hashOf("raw-token")).isNotEqualTo("raw-token");
        assertThat(token.getExpiresAt()).isEqualTo(NOW.plus(VALIDITY));
        assertThat(token.isUsed()).isFalse();
    }

    @Test
    void shouldExpireAtTheEndOfItsValidity() {
        PasswordResetToken token = PasswordResetToken.issue(userId, "raw-token", NOW, VALIDITY);

        assertThat(token.isExpired(NOW.plus(VALIDITY).minusSeconds(1))).isFalse();
        assertThat(token.isExpired(NOW.plus(VALIDITY))).isTrue();
    }

    @Test
    void shouldBeUsableOnlyOnceAndBeforeExpiry() {
        PasswordResetToken token = PasswordResetToken.issue(userId, "raw-token", NOW, VALIDITY);
        token.markUsed(NOW.plusSeconds(10));

        assertThat(token.getUsedAt()).contains(NOW.plusSeconds(10));
        assertThatIllegalStateException().isThrownBy(() -> token.markUsed(NOW.plusSeconds(20)));

        PasswordResetToken expired = PasswordResetToken.issue(userId, "other", NOW, VALIDITY);
        assertThatIllegalStateException().isThrownBy(() -> expired.markUsed(NOW.plus(VALIDITY)));
    }

    @Test
    void shouldRejectExpiryBeforeCreation() {
        assertThatIllegalArgumentException().isThrownBy(() ->
            PasswordResetToken.reconstitute(UUID.randomUUID(), userId, "hash", NOW, NOW, null));
    }
}
