package com.aiplatform.middleware.domain.audit;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.domain.user.UserId;

/**
 * One line of the audit log: who did what, on what, when. Immutable and
 * append-only.
 *
 * @param actorId  user who acted; empty for the system or an anonymous request
 * @param targetId identifier of the target, read according to {@code targetType}
 * @param details  small free context (names, previous values...), at most
 *                 {@value #MAX_DETAILS} entries; longer keys and values are cut
 *                 to {@value #MAX_DETAIL_LENGTH} characters
 */
public record AuditEvent(
    AuditEventId id,
    Instant occurredAt,
    Optional<UserId> actorId,
    AuditAction action,
    AuditTargetType targetType,
    String targetId,
    Map<String, String> details
) {

    public static final int MAX_DETAILS = 20;
    public static final int MAX_TARGET_ID_LENGTH = 255;
    public static final int MAX_DETAIL_LENGTH = 500;

    public AuditEvent {
        Objects.requireNonNull(id, "Audit event id is required");
        Objects.requireNonNull(occurredAt, "Occurrence time is required");
        Objects.requireNonNull(actorId, "Actor is required (empty for none)");
        Objects.requireNonNull(action, "Action is required");
        Objects.requireNonNull(targetType, "Target type is required");
        Objects.requireNonNull(targetId, "Target id is required");
        Objects.requireNonNull(details, "Details are required");

        if (targetId.isBlank() || targetId.length() > MAX_TARGET_ID_LENGTH) {
            throw new IllegalArgumentException(
                "Target id must be between 1 and " + MAX_TARGET_ID_LENGTH + " characters");
        }
        if (details.size() > MAX_DETAILS) {
            throw new IllegalArgumentException("At most " + MAX_DETAILS + " details");
        }

        Map<String, String> copy = new LinkedHashMap<>();
        details.forEach((key, value) -> {
            Objects.requireNonNull(key, "Detail key is required");
            Objects.requireNonNull(value, "Detail value is required");
            copy.put(truncate(key), truncate(value));
        });
        details = Collections.unmodifiableMap(copy);
    }

    /** A new event, now. */
    public static AuditEvent record(
        Instant now,
        UserId actorId,
        AuditAction action,
        AuditTargetType targetType,
        String targetId,
        Map<String, String> details
    ) {
        return new AuditEvent(
            AuditEventId.generate(), now, Optional.ofNullable(actorId),
            action, targetType, targetId, details);
    }

    private static String truncate(String value) {
        return value.length() <= MAX_DETAIL_LENGTH ? value : value.substring(0, MAX_DETAIL_LENGTH);
    }
}
