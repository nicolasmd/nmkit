package com.aiplatform.middleware.application.port.in.admin.audit;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditTargetType;

/**
 * One audit event as shown to a platform administrator.
 *
 * @param actorId     null for the system or an anonymous request
 * @param actorEmail  current email of the actor; null without actor
 * @param targetEmail current email of the target user; null if the target is not a user
 */
public record AuditEventView(
    UUID id,
    Instant occurredAt,
    AuditAction action,
    UUID actorId,
    String actorEmail,
    AuditTargetType targetType,
    String targetId,
    String targetEmail,
    Map<String, String> details
) {
    public AuditEventView {
        details = Map.copyOf(details);
    }
}
