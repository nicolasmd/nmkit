package com.aiplatform.middleware.infrastructure.adapter.in.web.organization;

import java.util.UUID;

import jakarta.validation.Valid;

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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aiplatform.middleware.application.port.in.organization.activate.ActivateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.activate.ActivateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.deactivate.DeactivateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.deactivate.DeactivateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.getmine.GetMyOrganizationsQuery;
import com.aiplatform.middleware.application.port.in.organization.getmine.GetMyOrganizationsResult;
import com.aiplatform.middleware.application.port.in.organization.getmine.GetMyOrganizationsUseCase;
import com.aiplatform.middleware.application.port.in.organization.get.GetOrganizationQuery;
import com.aiplatform.middleware.application.port.in.organization.get.GetOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.update.UpdateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.update.UpdateOrganizationUseCase;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

@Tag(name = "Organization", description = "Organization creation, listing and status management")
@RestController
@RequestMapping("/api/organizations")
public class OrganizationController {

    private final CreateOrganizationUseCase createOrganizationUseCase;
    private final GetOrganizationUseCase getOrganizationUseCase;
    private final GetMyOrganizationsUseCase getMyOrganizationsUseCase;
    private final UpdateOrganizationUseCase updateOrganizationUseCase;
    private final ActivateOrganizationUseCase activateOrganizationUseCase;
    private final DeactivateOrganizationUseCase deactivateOrganizationUseCase;

    public OrganizationController(
        CreateOrganizationUseCase createOrganizationUseCase,
        GetOrganizationUseCase getOrganizationUseCase,
        GetMyOrganizationsUseCase getMyOrganizationsUseCase,
        UpdateOrganizationUseCase updateOrganizationUseCase,
        ActivateOrganizationUseCase activateOrganizationUseCase,
        DeactivateOrganizationUseCase deactivateOrganizationUseCase
    ) {
        this.createOrganizationUseCase = createOrganizationUseCase;
        this.getOrganizationUseCase = getOrganizationUseCase;
        this.getMyOrganizationsUseCase = getMyOrganizationsUseCase;
        this.updateOrganizationUseCase = updateOrganizationUseCase;
        this.activateOrganizationUseCase = activateOrganizationUseCase;
        this.deactivateOrganizationUseCase = deactivateOrganizationUseCase;
    }

    @Operation(
        summary = "Register a new organization",
        description = """
            Creates a new organization. The organization starts with the \
            `INACTIVE` status and the current user becomes its first `ADMIN` member.

            The current user must have verified their email address: \
            otherwise `403` with the title `Email not verified`.

            Requires an authenticated session and a valid CSRF token \
            (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "201", description = "Organization created")
    @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user's email is not verified", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<OrganizationResponse> register(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Valid @RequestBody CreateOrganizationRequest request
    ) {
        CreateOrganizationCommand command = new CreateOrganizationCommand(
            request.name(),
            authenticatedUser.getUserId()
        );

        OrganizationView result = this.createOrganizationUseCase.execute(command);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(OrganizationResponse.from(result));
    }

    @Operation(
        summary = "Get an organization",
        description = """
            Returns the details of an organization. Only active members of \
            the organization can read it; for anyone else the organization \
            is reported as not found.

            Requires an authenticated session.
            """
    )
    @ApiResponse(responseCode = "200", description = "Organization retrieved")
    @ApiResponse(responseCode = "400", description = "Invalid organization identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found, or the current user is not an active member", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{organizationId}")
    public ResponseEntity<OrganizationResponse> getOrganization(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId
    ) {
        GetOrganizationQuery query = new GetOrganizationQuery(
            OrganizationId.from(organizationId),
            authenticatedUser.getUserId()
        );

        OrganizationView result = this.getOrganizationUseCase.execute(query);

        return ResponseEntity.ok(OrganizationResponse.from(result));
    }

    @Operation(
        summary = "List current user organizations",
        description = """
            Returns the organizations the currently authenticated user is an \
            active member of, with the user's role in each one. \
            Suspended memberships are not listed.

            Requires an authenticated session.
            """
    )
    @ApiResponse(responseCode = "200", description = "Organizations retrieved (possibly empty)")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public ResponseEntity<GetMyOrganizationsResponse> getMyOrganizations(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser
    ) {
        GetMyOrganizationsResult result = this.getMyOrganizationsUseCase.execute(
            new GetMyOrganizationsQuery(authenticatedUser.getUserId())
        );

        return ResponseEntity.ok(GetMyOrganizationsResponse.from(result));
    }


    @Operation(
        summary = "Update an organization",
        description = """
            Replaces the editable information of an organization (currently \
            its name). As with any `PUT`, every field must be sent. Values \
            are trimmed; sending the current values changes nothing \
            (`updatedAt` is kept). The status is changed with the \
            `/activate` and `/deactivate` endpoints.

            Only active `ADMIN` members can update the organization. \
            Other active members get `403`; non-members and suspended \
            members get `404`, so the organization's existence is not revealed.

            A `SUSPENDED` organization (suspended by a platform administrator) \
            cannot be modified: `403` with the title `Organization suspended`.

            Requires an authenticated session and a valid CSRF token \
            (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "200", description = "Organization updated")
    @ApiResponse(responseCode = "400", description = "Invalid request body or organization identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not an administrator of the organization, or the organization is suspended by the platform", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found, or the current user is not an active member", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PutMapping("/{organizationId}")
    public ResponseEntity<OrganizationResponse> updateOrganization(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId,
        @Valid @RequestBody UpdateOrganizationRequest request
    ) {
        OrganizationView result = this.updateOrganizationUseCase.execute(
            new UpdateOrganizationCommand(
                OrganizationId.from(organizationId),
                authenticatedUser.getUserId(),
                request.name()
            )
        );

        return ResponseEntity.ok(OrganizationResponse.from(result));
    }

    @Operation(
        summary = "Activate an organization",
        description = """
            Sets the organization status to `ACTIVE`. Organizations are created \
            `INACTIVE`. Activating an already active organization changes \
            nothing (`updatedAt` is kept). No request body.

            Only active `ADMIN` members can activate the organization. \
            Other active members get `403`; non-members and suspended \
            members get `404`, so the organization's existence is not revealed.

            A `SUSPENDED` organization (suspended by a platform administrator) \
            cannot be modified: `403` with the title `Organization suspended`.

            Requires an authenticated session and a valid CSRF token \
            (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "200", description = "Organization activated (or already active)")
    @ApiResponse(responseCode = "400", description = "Invalid organization identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not an administrator of the organization, or the organization is suspended by the platform", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found, or the current user is not an active member", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{organizationId}/activate")
    public ResponseEntity<OrganizationResponse> activateOrganization(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId
    ) {
        OrganizationView result = this.activateOrganizationUseCase.execute(
            new ActivateOrganizationCommand(
                OrganizationId.from(organizationId),
                authenticatedUser.getUserId()
            )
        );

        return ResponseEntity.ok(OrganizationResponse.from(result));
    }

    @Operation(
        summary = "Deactivate an organization",
        description = """
            Sets the organization status to `INACTIVE`. Deactivating an \
            already inactive organization changes nothing (`updatedAt` is kept). \
            No request body. The organization can be activated again with \
            `POST /api/organizations/{organizationId}/activate`.

            Only active `ADMIN` members can deactivate the organization. \
            Other active members get `403`; non-members and suspended \
            members get `404`, so the organization's existence is not revealed.

            A `SUSPENDED` organization (suspended by a platform administrator) \
            cannot be modified: `403` with the title `Organization suspended`.

            Requires an authenticated session and a valid CSRF token \
            (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "200", description = "Organization deactivated (or already inactive)")
    @ApiResponse(responseCode = "400", description = "Invalid organization identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not an administrator of the organization, or the organization is suspended by the platform", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found, or the current user is not an active member", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{organizationId}/deactivate")
    public ResponseEntity<OrganizationResponse> deactivateOrganization(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId
    ) {
        OrganizationView result = this.deactivateOrganizationUseCase.execute(
            new DeactivateOrganizationCommand(
                OrganizationId.from(organizationId),
                authenticatedUser.getUserId()
            )
        );

        return ResponseEntity.ok(OrganizationResponse.from(result));
    }
}
