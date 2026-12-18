package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.admin.audit.AuditEventView;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditTargetType;

@Schema(name = "AuditEvent", description = "One line of the audit log")
public record AuditEventResponse(
    @Schema(example = "6a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d")
    UUID id,
    @Schema(example = "2026-03-10T08:00:00Z")
    Instant occurredAt,
    @Schema(example = "USER_SUSPENDED")
    AuditAction action,
    @Schema(description = "User who acted; null for the system or an anonymous request (password reset link, login lock...)")
    UUID actorId,
    @Schema(description = "Current email of the actor; null without actor", example = "admin@acme.com")
    String actorEmail,
    @Schema(example = "USER")
    AuditTargetType targetType,
    @Schema(description = "User, organization or onboarding email id; typed email or IP for LOGIN",
        example = "0b8f0e8a-3c3e-4b8e-9d2f-1c2b3a4d5e6f")
    String targetId,
    @Schema(description = "Current email of the target user; null if the target is not a user", example = "jane.doe@acme.com")
    String targetEmail,
    @Schema(description = "Context at the time of the event (names, previous values...)",
        example = "{\"email\": \"jane.doe@acme.com\"}")
    Map<String, String> details
) {
    public static AuditEventResponse from(AuditEventView view) {
        return new AuditEventResponse(
            view.id(), view.occurredAt(), view.action(), view.actorId(), view.actorEmail(),
            view.targetType(), view.targetId(), view.targetEmail(), view.details());
    }
}
