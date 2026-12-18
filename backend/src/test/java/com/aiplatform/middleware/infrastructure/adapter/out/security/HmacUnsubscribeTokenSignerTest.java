package com.aiplatform.middleware.infrastructure.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.aiplatform.middleware.domain.user.UserId;

class HmacUnsubscribeTokenSignerTest {

    private static final String SECRET = "test-secret-with-at-least-32-characters!";

    private final HmacUnsubscribeTokenSigner signer = new HmacUnsubscribeTokenSigner(SECRET);

    @Test
    void shouldVerifyItsOwnToken() {
        UserId userId = UserId.generate();

        String token = signer.sign(userId);

        assertThat(token).matches("[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+");
        assertThat(signer.verify(token)).contains(userId);
    }

    @Test
    void shouldBeDeterministicSoOldLinksKeepWorking() {
        UserId userId = UserId.generate();

        assertThat(signer.sign(userId)).isEqualTo(signer.sign(userId));
    }

    @Test
    void shouldRejectTokenSignedWithAnotherSecret() {
        HmacUnsubscribeTokenSigner other = new HmacUnsubscribeTokenSigner("another-secret-with-at-least-32-chars!!");

        String token = other.sign(UserId.generate());

        assertThat(signer.verify(token)).isEmpty();
    }

    @Test
    void shouldRejectTokenWhoseUserIdWasSwapped() {
        String victim = signer.sign(UserId.generate());
        String attacker = signer.sign(UserId.generate());
        String forged = victim.substring(0, victim.indexOf('.')) + attacker.substring(attacker.indexOf('.'));

        assertThat(signer.verify(forged)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "no-dot", "a.b.c", "!!!.???", "AAAA.AAAA", "."})
    void shouldRejectMalformedTokens(String token) {
        assertThat(signer.verify(token)).isEmpty();
    }

    @Test
    void shouldRejectNullToken() {
        assertThat(signer.verify(null)).isEmpty();
    }

    @Test
    void shouldRefuseShortSecret() {
        assertThatThrownBy(() -> new HmacUnsubscribeTokenSigner("too-short"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("32");
    }
}
