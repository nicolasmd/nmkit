package com.aiplatform.middleware.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.domain.shared.SecretTokens;

class EmailChangeRequestTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final Duration VALIDITY = Duration.ofHours(24);
    private final UserId userId = UserId.generate();
    private final Email newEmail = new Email("jane@new.com");

    @Test
    void shouldKeepTheNewEmailAndOnlyTheHashOfTheToken() {
        EmailChangeRequest request = EmailChangeRequest.issue(userId, newEmail, "raw-token", NOW, VALIDITY);

        assertThat(request.getNewEmail()).isEqualTo(newEmail);
        assertThat(request.getTokenHash()).isEqualTo(SecretTokens.hashOf("raw-token"));
        assertThat(request.getExpiresAt()).isEqualTo(NOW.plus(VALIDITY));
    }

    @Test
    void shouldBeUsableOnlyOnceAndBeforeExpiry() {
        EmailChangeRequest request = EmailChangeRequest.issue(userId, newEmail, "raw-token", NOW, VALIDITY);
        assertThat(request.isExpired(NOW.plus(VALIDITY))).isTrue();

        request.markUsed(NOW.plusSeconds(10));
        assertThat(request.isUsed()).isTrue();
        assertThatIllegalStateException().isThrownBy(() -> request.markUsed(NOW.plusSeconds(20)));

        EmailChangeRequest expired = EmailChangeRequest.issue(userId, newEmail, "other", NOW, VALIDITY);
        assertThatIllegalStateException().isThrownBy(() -> expired.markUsed(NOW.plus(VALIDITY)));
    }

    @Test
    void shouldRejectExpiryBeforeCreation() {
        assertThatIllegalArgumentException().isThrownBy(() ->
            EmailChangeRequest.reconstitute(UUID.randomUUID(), userId, newEmail, "hash", NOW, NOW.minusSeconds(1), null));
    }
}
