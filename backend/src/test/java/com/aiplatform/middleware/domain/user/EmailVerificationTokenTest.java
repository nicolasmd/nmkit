package com.aiplatform.middleware.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class EmailVerificationTokenTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    private static final Duration VALIDITY = Duration.ofHours(24);
    private static final UserId USER_ID = UserId.generate();

    @Test
    void shouldStoreOnlyTheHashOfTheRawToken() {
        EmailVerificationToken token = EmailVerificationToken.issue(USER_ID, "raw-token", NOW, VALIDITY);

        assertThat(token.getTokenHash())
            .isNotEqualTo("raw-token")
            .hasSize(64)
            .isEqualTo(EmailVerificationToken.hashOf("raw-token"));
        assertThat(token.getUserId()).isEqualTo(USER_ID);
        assertThat(token.getCreatedAt()).isEqualTo(NOW);
        assertThat(token.getExpiresAt()).isEqualTo(NOW.plus(VALIDITY));
        assertThat(token.isUsed()).isFalse();
    }

    @Test
    void shouldHashWithSha256() {
        // Known SHA-256 test vector
        assertThat(EmailVerificationToken.hashOf("abc"))
            .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void shouldExpireAtExpirationInstant() {
        EmailVerificationToken token = EmailVerificationToken.issue(USER_ID, "raw", NOW, VALIDITY);

        assertThat(token.isExpired(NOW.plus(VALIDITY).minusMillis(1))).isFalse();
        assertThat(token.isExpired(NOW.plus(VALIDITY))).isTrue();
    }

    @Test
    void shouldBeUsedOnlyOnce() {
        EmailVerificationToken token = EmailVerificationToken.issue(USER_ID, "raw", NOW, VALIDITY);
        Instant later = NOW.plusSeconds(60);

        token.markUsed(later);

        assertThat(token.isUsed()).isTrue();
        assertThat(token.getUsedAt()).contains(later);
        assertThatThrownBy(() -> token.markUsed(later))
            .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldNotBeUsableOnceExpired() {
        EmailVerificationToken token = EmailVerificationToken.issue(USER_ID, "raw", NOW, VALIDITY);

        assertThatThrownBy(() -> token.markUsed(NOW.plus(VALIDITY)))
            .isInstanceOf(IllegalStateException.class);
        assertThat(token.isUsed()).isFalse();
    }

    @Test
    void shouldRejectNonPositiveValidity() {
        assertThatThrownBy(() -> EmailVerificationToken.issue(USER_ID, "raw", NOW, Duration.ZERO))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRequireRawToken() {
        assertThatThrownBy(() -> EmailVerificationToken.hashOf(null))
            .isInstanceOf(NullPointerException.class);
    }
}
