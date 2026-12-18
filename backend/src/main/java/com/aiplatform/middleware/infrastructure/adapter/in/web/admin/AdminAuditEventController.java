package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.aiplatform.middleware.application.port.in.admin.audit.list.ListAuditEventsQuery;
import com.aiplatform.middleware.application.port.in.admin.audit.list.ListAuditEventsUseCase;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/** Read access to the audit log, reserved to platform administrators. */
@Tag(name = "Platform administration - audit log", description = "Who did what, reserved to platform administrators")
@RestController
@RequestMapping("/api/admin/audit-events")
public class AdminAuditEventController {

    private final ListAuditEventsUseCase listAuditEventsUseCase;

    public AdminAuditEventController(ListAuditEventsUseCase listAuditEventsUseCase) {
        this.listAuditEventsUseCase = listAuditEventsUseCase;
    }

    @Operation(
        summary = "Read the audit log",
        description = """
            Returns the audit events, newest first, one page at a time. \
            Recorded: platform administration actions (users, administrators, \
            organizations, onboarding emails) and sensitive account events \
            (password changed or reset, email changed, login locked after too \
            many failures). An action that changed nothing is not recorded. \
            Every filter is optional; `targetId` requires `targetType`, \
            `from` (inclusive) must be before `to` (exclusive).

            Platform administrators only. Requires an authenticated session.
            """
    )
    @ApiResponse(responseCode = "200", description = "One page of audit events")
    @ApiResponse(responseCode = "400", description = "Invalid filter, page or size", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "The current user is not a platform administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public ResponseEntity<AuditEventPageResponse> listAuditEvents(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Only events of this actor (user id)")
        @RequestParam(name = "actorId", required = false) UUID actorId,
        @Parameter(description = "Only events on this kind of target", example = "USER")
        @RequestParam(name = "targetType", required = false) AuditTargetType targetType,
        @Parameter(description = "Only events on this target (requires targetType)", example = "0b8f0e8a-3c3e-4b8e-9d2f-1c2b3a4d5e6f")
        @RequestParam(name = "targetId", required = false) @Size(max = AuditEvent.MAX_TARGET_ID_LENGTH) String targetId,
        @Parameter(description = "Only this action", example = "USER_SUSPENDED")
        @RequestParam(name = "action", required = false) AuditAction action,
        @Parameter(description = "From this instant, inclusive (ISO-8601)", example = "2026-03-01T00:00:00Z")
        @RequestParam(name = "from", required = false) Instant from,
        @Parameter(description = "Until this instant, exclusive (ISO-8601)", example = "2026-04-01T00:00:00Z")
        @RequestParam(name = "to", required = false) Instant to,
        @Parameter(description = "Zero-based page index", example = "0")
        @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
        @Parameter(description = "Page size (1 to 100)", example = "50")
        @RequestParam(name = "size", defaultValue = "50") @Min(1) @Max(ListAuditEventsQuery.MAX_SIZE) int size
    ) {
        ListAuditEventsQuery query;
        try {
            query = new ListAuditEventsQuery(
                authenticatedUser.getUserId(),
                Optional.ofNullable(actorId).map(UserId::from),
                Optional.ofNullable(targetType),
                Optional.ofNullable(targetId),
                Optional.ofNullable(action),
                Optional.ofNullable(from),
                Optional.ofNullable(to),
                page,
                size);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }

        return ResponseEntity.ok(AuditEventPageResponse.from(listAuditEventsUseCase.execute(query)));
    }
}
