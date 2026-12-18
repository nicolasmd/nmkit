package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aiplatform.middleware.application.port.in.admin.organization.get.GetOrganizationDetailsQuery;
import com.aiplatform.middleware.application.port.in.admin.organization.get.GetOrganizationDetailsUseCase;
import com.aiplatform.middleware.application.port.in.admin.organization.list.ListOrganizationsQuery;
import com.aiplatform.middleware.application.port.in.admin.organization.list.ListOrganizationsUseCase;
import com.aiplatform.middleware.application.port.in.admin.organization.suspend.SuspendOrganizationCommand;
import com.aiplatform.middleware.application.port.in.admin.organization.suspend.SuspendOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.admin.organization.unsuspend.UnsuspendOrganizationCommand;
import com.aiplatform.middleware.application.port.in.admin.organization.unsuspend.UnsuspendOrganizationUseCase;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.infrastructure.adapter.in.web.organization.OrganizationResponse;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * Platform administration of organizations. Everything under /api/admin is
 * guarded twice: by URL in UserSecurityConfiguration (ROLE_PLATFORM_ADMIN)
 * and by PlatformAccessPolicy in each use case (role re-read from the database).
 */
@Tag(name = "Platform administration - organizations", description = "Organization management reserved to platform administrators")
@RestController
@RequestMapping("/api/admin/organizations")
public class AdminOrganizationController {

    private final ListOrganizationsUseCase listOrganizationsUseCase;
    private final GetOrganizationDetailsUseCase getOrganizationDetailsUseCase;
    private final SuspendOrganizationUseCase suspendOrganizationUseCase;
    private final UnsuspendOrganizationUseCase unsuspendOrganizationUseCase;

    public AdminOrganizationController(
        ListOrganizationsUseCase listOrganizationsUseCase,
        GetOrganizationDetailsUseCase getOrganizationDetailsUseCase,
        SuspendOrganizationUseCase suspendOrganizationUseCase,
        UnsuspendOrganizationUseCase unsuspendOrganizationUseCase
    ) {
        this.listOrganizationsUseCase = listOrganizationsUseCase;
        this.getOrganizationDetailsUseCase = getOrganizationDetailsUseCase;
        this.suspendOrganizationUseCase = suspendOrganizationUseCase;
        this.unsuspendOrganizationUseCase = unsuspendOrganizationUseCase;
    }

    @Operation(
        summary = "List all organizations",
        description = """
            Returns every organization of the platform, newest first, \
            one page at a time.

            Platform administrators only. Requires an authenticated session.
            """
    )
    @ApiResponse(responseCode = "200", description = "One page of organizations")
    @ApiResponse(responseCode = "400", description = "Invalid page or size", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "The current user is not a platform administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public ResponseEntity<OrganizationPageResponse> listOrganizations(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Zero-based page index", example = "0")
        @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
        @Parameter(description = "Page size (1 to 100)", example = "20")
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(ListOrganizationsQuery.MAX_SIZE) int size
    ) {
        return ResponseEntity.ok(OrganizationPageResponse.from(
            listOrganizationsUseCase.execute(
                new ListOrganizationsQuery(authenticatedUser.getUserId(), page, size))));
    }

    @Operation(
        summary = "Get an organization with its members and invitations",
        description = """
            Returns the organization, whatever its status, with every member \
            (active or suspended, oldest first, with the platform status of \
            their account) and its pending invitations (expired or not, \
            newest first).

            Platform administrators only. Requires an authenticated session.
            """
    )
    @ApiResponse(responseCode = "200", description = "The organization")
    @ApiResponse(responseCode = "400", description = "Invalid organization identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "The current user is not a platform administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{organizationId}")
    public ResponseEntity<OrganizationDetailResponse> getOrganization(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId
    ) {
        return ResponseEntity.ok(OrganizationDetailResponse.from(
            getOrganizationDetailsUseCase.execute(new GetOrganizationDetailsQuery(
                OrganizationId.from(organizationId),
                authenticatedUser.getUserId()))));
    }

    @Operation(
        summary = "Suspend an organization",
        description = """
            Sets the organization status to `SUSPENDED`, whatever its current \
            status. Its administrators can no longer modify it (update, \
            activate, deactivate, add members get `403` with the title \
            `Organization suspended`); its members can still read it. \
            Suspending an already suspended organization changes nothing. \
            No request body.

            Platform administrators only. Requires an authenticated session \
            and a valid CSRF token (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "200", description = "Organization suspended (or already suspended)")
    @ApiResponse(responseCode = "400", description = "Invalid organization identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{organizationId}/suspend")
    public ResponseEntity<OrganizationResponse> suspendOrganization(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId
    ) {
        return ResponseEntity.ok(OrganizationResponse.from(
            suspendOrganizationUseCase.execute(new SuspendOrganizationCommand(
                OrganizationId.from(organizationId),
                authenticatedUser.getUserId()))));
    }

    @Operation(
        summary = "Lift the suspension of an organization",
        description = """
            Sets a `SUSPENDED` organization back to `ACTIVE`. An organization \
            that is not suspended is left unchanged. No request body.

            Platform administrators only. Requires an authenticated session \
            and a valid CSRF token (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "200", description = "Suspension lifted (or the organization was not suspended)")
    @ApiResponse(responseCode = "400", description = "Invalid organization identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{organizationId}/unsuspend")
    public ResponseEntity<OrganizationResponse> unsuspendOrganization(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId
    ) {
        return ResponseEntity.ok(OrganizationResponse.from(
            unsuspendOrganizationUseCase.execute(new UnsuspendOrganizationCommand(
                OrganizationId.from(organizationId),
                authenticatedUser.getUserId()))));
    }
}
