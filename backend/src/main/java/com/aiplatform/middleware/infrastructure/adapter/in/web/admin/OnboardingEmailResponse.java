package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import java.time.Instant;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailView;

@Schema(name = "OnboardingEmail", description = "Onboarding email, as stored")
public record OnboardingEmailResponse(
    @Schema(description = "Onboarding email identifier", example = "7d3e0b52-1a01-4c00-9a00-000000000101")
    UUID id,
    @Schema(description = "Internal label", example = "J+1 · Bienvenue (sans organisation)")
    String name,
    @Schema(description = "Calendar days after the account creation", example = "1")
    int delayDays,
    @Schema(description = "Targeted users", example = "WITHOUT_ORGANIZATION",
        allowableValues = {"ALL", "WITHOUT_ORGANIZATION", "WITH_ORGANIZATION", "ORGANIZATION_WITHOUT_TEAM"})
    String audience,
    @Schema(description = "Subject line", example = "Bienvenue {{firstName}} !")
    String subject,
    @Schema(description = "Body in HTML, as stored after cleaning: compare with what was sent to see what was removed")
    String bodyHtml,
    @Schema(description = "`ACTIVE`: sent by the daily run; `PAUSED`: not sent, editable; `ARCHIVED`: withdrawn, read only",
        example = "PAUSED", allowableValues = {"ACTIVE", "PAUSED", "ARCHIVED"})
    String status,
    @Schema(description = "Creation date (UTC)", example = "2026-01-01T10:00:00Z")
    Instant createdAt,
    @Schema(description = "Last modification date (UTC)", example = "2026-01-02T15:30:00Z")
    Instant updatedAt
) {
    public static OnboardingEmailResponse from(OnboardingEmailView view) {
        return new OnboardingEmailResponse(
            view.id(),
            view.name(),
            view.delayDays(),
            view.audience().name(),
            view.subject(),
            view.bodyHtml(),
            view.status().name(),
            view.createdAt(),
            view.updatedAt()
        );
    }
}
