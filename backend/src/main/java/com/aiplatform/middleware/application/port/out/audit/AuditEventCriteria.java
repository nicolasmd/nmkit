package com.aiplatform.middleware.application.port.out.audit;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Filters of the audit log; each empty criterion matches everything.
 *
 * @param targetId only with a target type (an id alone is ambiguous)
 * @param from     inclusive
 * @param to       exclusive
 */
public record AuditEventCriteria(
    Optional<UserId> actorId,
    Optional<AuditTargetType> targetType,
    Optional<String> targetId,
    Optional<AuditAction> action,
    Optional<Instant> from,
    Optional<Instant> to
) {

    public AuditEventCriteria {
        Objects.requireNonNull(actorId);
        Objects.requireNonNull(targetType);
        Objects.requireNonNull(targetId);
        Objects.requireNonNull(action);
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);

        if (targetId.isPresent() && targetType.isEmpty()) {
            throw new IllegalArgumentException("Target id requires a target type");
        }
        if (from.isPresent() && to.isPresent() && !from.get().isBefore(to.get())) {
            throw new IllegalArgumentException("From must be before to");
        }
    }

    public static AuditEventCriteria none() {
        return new AuditEventCriteria(
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty());
    }
}
