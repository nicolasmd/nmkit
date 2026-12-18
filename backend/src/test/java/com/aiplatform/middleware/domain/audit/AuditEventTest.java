package com.aiplatform.middleware.domain.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.aiplatform.middleware.domain.user.UserId;

class AuditEventTest {

    private static final Instant NOW = Instant.parse("2026-03-10T08:00:00Z");

    @Test
    void shouldRecordAnEventWithOrWithoutActor() {
        UserId actor = UserId.generate();

        AuditEvent withActor = AuditEvent.record(
            NOW, actor, AuditAction.USER_SUSPENDED, AuditTargetType.USER, "target", Map.of("email", "a@b.c"));
        AuditEvent anonymous = AuditEvent.record(
            NOW, null, AuditAction.LOGIN_LOCKED, AuditTargetType.LOGIN, "1.2.3.4", Map.of());

        assertThat(withActor.actorId()).contains(actor);
        assertThat(withActor.details()).containsExactly(Map.entry("email", "a@b.c"));
        assertThat(anonymous.actorId()).isEmpty();
        assertThat(withActor.id()).isNotEqualTo(anonymous.id());
    }

    @Test
    void shouldCopyDetailsKeepingTheirOrder() {
        Map<String, String> details = new LinkedHashMap<>();
        details.put("b", "1");
        details.put("a", "2");

        AuditEvent event = AuditEvent.record(NOW, null, AuditAction.EMAIL_CHANGED, AuditTargetType.USER, "t", details);
        details.put("c", "3");

        assertThat(event.details().keySet()).containsExactly("b", "a");
        assertThatThrownBy(() -> event.details().put("x", "y")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldCutLongDetailValues() {
        AuditEvent event = AuditEvent.record(
            NOW, null, AuditAction.EMAIL_CHANGED, AuditTargetType.USER, "t", Map.of("k", "x".repeat(600)));

        assertThat(event.details().get("k")).hasSize(AuditEvent.MAX_DETAIL_LENGTH);
    }

    @Test
    void shouldRejectInvalidTargetIdOrTooManyDetails() {
        assertThatIllegalArgumentException().isThrownBy(() -> AuditEvent.record(
            NOW, null, AuditAction.EMAIL_CHANGED, AuditTargetType.USER, " ", Map.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> AuditEvent.record(
            NOW, null, AuditAction.EMAIL_CHANGED, AuditTargetType.USER, "x".repeat(256), Map.of()));

        Map<String, String> tooMany = new HashMap<>();
        for (int i = 0; i <= AuditEvent.MAX_DETAILS; i++) {
            tooMany.put("k" + i, "v");
        }
        assertThatIllegalArgumentException().isThrownBy(() -> AuditEvent.record(
            NOW, null, AuditAction.EMAIL_CHANGED, AuditTargetType.USER, "t", tooMany));
    }
}
