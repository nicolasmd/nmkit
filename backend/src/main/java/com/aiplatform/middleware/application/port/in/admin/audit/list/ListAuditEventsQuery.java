package com.aiplatform.middleware.application.port.in.admin.audit.list;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Filters of the audit log; each empty filter matches everything.
 *
 * @param targetId only together with a target type
 * @param from     inclusive
 * @param to       exclusive
 * @param page     zero-based page index
 * @param size     page size, between 1 and {@value #MAX_SIZE}
 */
public record ListAuditEventsQuery(
    UserId requesterId,
    Optional<UserId> actorId,
    Optional<AuditTargetType> targetType,
    Optional<String> targetId,
    Optional<AuditAction> action,
    Optional<Instant> from,
    Optional<Instant> to,
    int page,
    int size
) {

    public static final int MAX_SIZE = 100;

    public ListAuditEventsQuery {
        Objects.requireNonNull(requesterId, "Requester id is required");
        Objects.requireNonNull(actorId);
        Objects.requireNonNull(targetType);
        Objects.requireNonNull(targetId);
        Objects.requireNonNull(action);
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);

        targetId = targetId.map(String::trim).filter(value -> !value.isEmpty());
        if (targetId.isPresent() && targetType.isEmpty()) {
            throw new IllegalArgumentException("targetId requires targetType");
        }
        if (from.isPresent() && to.isPresent() && !from.get().isBefore(to.get())) {
            throw new IllegalArgumentException("from must be before to");
        }
        if (page < 0) {
            throw new IllegalArgumentException("Page must be zero or positive");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("Size must be between 1 and " + MAX_SIZE);
        }
    }
}
