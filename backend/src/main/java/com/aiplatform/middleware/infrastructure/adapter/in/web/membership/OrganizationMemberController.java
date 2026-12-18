package com.aiplatform.middleware.infrastructure.adapter.in.web.membership;

import java.util.List;
import java.util.UUID;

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

import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.changerole.ChangeOrganizationMemberRoleCommand;
import com.aiplatform.middleware.application.port.in.organization.member.changerole.ChangeOrganizationMemberRoleUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.get.GetOrganizationMemberQuery;
import com.aiplatform.middleware.application.port.in.organization.member.get.GetOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.list.GetOrganizationMembersQuery;
import com.aiplatform.middleware.application.port.in.organization.member.list.GetOrganizationMembersUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.reactivate.ReactivateOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.reactivate.ReactivateOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.suspend.SuspendOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.suspend.SuspendOrganizationMemberUseCase;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Organization members", description = "Listing and management of the members of an organization")
@RestController
@RequestMapping("/api/organizations/{organizationId}/members")
public class OrganizationMemberController {

    private static final String WRITE_RULES = """

        Only active `ADMIN` members can do this. Other active members get \
        `403`; non-members and suspended members get `404`, so the \
        organization's existence is not revealed.

        A `SUSPENDED` organization (suspended by a platform administrator) \
        cannot be modified: `403` with the title `Organization suspended`.

        The current user must have verified their email address: \
        otherwise `403` with the title `Email not verified`.

        Requires an authenticated session and a valid CSRF token \
        (`X-XSRF-TOKEN` header).
        """;

    private static final String READ_RULES = """

        Any active member of the organization can do this; for anyone else \
        the organization is reported as not found.

        Requires an authenticated session.
        """;

    private static final String WRITE_FORBIDDEN = "Missing or invalid CSRF token, or the current user is not an administrator of the organization, or the organization is suspended by the platform, or the current user's email is not verified";

    private final AddOrganizationMemberUseCase addOrganizationMemberUseCase;
    private final GetOrganizationMembersUseCase getOrganizationMembersUseCase;
    private final GetOrganizationMemberUseCase getOrganizationMemberUseCase;
    private final ChangeOrganizationMemberRoleUseCase changeOrganizationMemberRoleUseCase;
    private final SuspendOrganizationMemberUseCase suspendOrganizationMemberUseCase;
    private final ReactivateOrganizationMemberUseCase reactivateOrganizationMemberUseCase;

    public OrganizationMemberController(
        AddOrganizationMemberUseCase addOrganizationMemberUseCase,
        GetOrganizationMembersUseCase getOrganizationMembersUseCase,
        GetOrganizationMemberUseCase getOrganizationMemberUseCase,
        ChangeOrganizationMemberRoleUseCase changeOrganizationMemberRoleUseCase,
        SuspendOrganizationMemberUseCase suspendOrganizationMemberUseCase,
        ReactivateOrganizationMemberUseCase reactivateOrganizationMemberUseCase
    ) {
        this.addOrganizationMemberUseCase = addOrganizationMemberUseCase;
        this.getOrganizationMembersUseCase = getOrganizationMembersUseCase;
        this.getOrganizationMemberUseCase = getOrganizationMemberUseCase;
        this.changeOrganizationMemberRoleUseCase = changeOrganizationMemberRoleUseCase;
        this.suspendOrganizationMemberUseCase = suspendOrganizationMemberUseCase;
        this.reactivateOrganizationMemberUseCase = reactivateOrganizationMemberUseCase;
    }

    @Operation(
        summary = "Add a member to an organization",
        description = """
            Adds an existing user to the organization with the given role. \
            The membership starts with the `ACTIVE` status.
            """ + WRITE_RULES
    )
    @ApiResponse(responseCode = "201", description = "Organization membership created")
    @ApiResponse(responseCode = "400", description = "Invalid request body or unknown role", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = WRITE_FORBIDDEN, content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found (or the current user is not an active member), or user to add not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The user is already a member of the organization", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<OrganizationMemberResponse> addOrganizationMember(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId,
        @Valid @RequestBody AddOrganizationMemberRequest request
    ) {
        OrganizationMemberView result = addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            authenticatedUser.getUserId(),
            UserId.from(request.userId()),
            request.role()
        ));

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(OrganizationMemberResponse.from(result));
    }

    @Operation(
        summary = "List the members of an organization",
        description = """
            Returns every member of the organization, `ACTIVE` and \
            `SUSPENDED`, ordered by membership date.
            """ + READ_RULES
    )
    @ApiResponse(responseCode = "200", description = "Members retrieved")
    @ApiResponse(responseCode = "400", description = "Invalid organization identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found, or the current user is not an active member", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public ResponseEntity<GetOrganizationMembersResponse> getOrganizationMembers(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId
    ) {
        List<OrganizationMemberView> result = getOrganizationMembersUseCase.execute(new GetOrganizationMembersQuery(
            OrganizationId.from(organizationId),
            authenticatedUser.getUserId()
        ));

        return ResponseEntity.ok(GetOrganizationMembersResponse.from(result));
    }

    @Operation(
        summary = "Get a member of an organization",
        description = """
            Returns one member of the organization, `ACTIVE` or `SUSPENDED`.
            """ + READ_RULES
    )
    @ApiResponse(responseCode = "200", description = "Member retrieved")
    @ApiResponse(responseCode = "400", description = "Invalid identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found (or the current user is not an active member), or the user is not a member", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{userId}")
    public ResponseEntity<OrganizationMemberResponse> getOrganizationMember(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId,
        @Parameter(description = "User identifier of the member", example = "8b2d4c6e-1a3f-4b5d-9e7f-0a1b2c3d4e5f")
        @PathVariable("userId") UUID userId
    ) {
        OrganizationMemberView result = getOrganizationMemberUseCase.execute(new GetOrganizationMemberQuery(
            OrganizationId.from(organizationId),
            authenticatedUser.getUserId(),
            UserId.from(userId)
        ));

        return ResponseEntity.ok(OrganizationMemberResponse.from(result));
    }

    @Operation(
        summary = "Change the role of a member",
        description = """
            Gives a member the `ADMIN` or `MEMBER` role. Setting the role \
            the member already has changes nothing.

            Administrators can demote themselves, but the last active \
            administrator cannot be demoted: `409` with the title \
            `Last administrator`.
            """ + WRITE_RULES
    )
    @ApiResponse(responseCode = "200", description = "Role changed (or unchanged)")
    @ApiResponse(responseCode = "400", description = "Invalid request body, identifier or unknown role", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = WRITE_FORBIDDEN, content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found (or the current user is not an active member), or the user is not a member", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The member is the last active administrator of the organization", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PutMapping("/{userId}/role")
    public ResponseEntity<OrganizationMemberResponse> changeOrganizationMemberRole(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId,
        @Parameter(description = "User identifier of the member", example = "8b2d4c6e-1a3f-4b5d-9e7f-0a1b2c3d4e5f")
        @PathVariable("userId") UUID userId,
        @Valid @RequestBody ChangeOrganizationMemberRoleRequest request
    ) {
        OrganizationMemberView result = changeOrganizationMemberRoleUseCase.execute(new ChangeOrganizationMemberRoleCommand(
            OrganizationId.from(organizationId),
            authenticatedUser.getUserId(),
            UserId.from(userId),
            request.role()
        ));

        return ResponseEntity.ok(OrganizationMemberResponse.from(result));
    }

    @Operation(
        summary = "Suspend a member",
        description = """
            Suspends a member: they lose access to the organization \
            immediately, but stay listed and keep their role so they can be \
            reactivated. Suspending a suspended member changes nothing.

            Administrators cannot suspend themselves (`409`, title \
            `Cannot suspend yourself`), and the last active administrator \
            cannot be suspended (`409`, title `Last administrator`).
            """ + WRITE_RULES
    )
    @ApiResponse(responseCode = "200", description = "Member suspended (or already suspended)")
    @ApiResponse(responseCode = "400", description = "Invalid identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = WRITE_FORBIDDEN, content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found (or the current user is not an active member), or the user is not a member", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The current user targets their own membership, or the member is the last active administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{userId}/suspend")
    public ResponseEntity<OrganizationMemberResponse> suspendOrganizationMember(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId,
        @Parameter(description = "User identifier of the member", example = "8b2d4c6e-1a3f-4b5d-9e7f-0a1b2c3d4e5f")
        @PathVariable("userId") UUID userId
    ) {
        OrganizationMemberView result = suspendOrganizationMemberUseCase.execute(new SuspendOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            authenticatedUser.getUserId(),
            UserId.from(userId)
        ));

        return ResponseEntity.ok(OrganizationMemberResponse.from(result));
    }

    @Operation(
        summary = "Reactivate a member",
        description = """
            Reactivates a suspended member, with the role they had before. \
            Reactivating an active member changes nothing.
            """ + WRITE_RULES
    )
    @ApiResponse(responseCode = "200", description = "Member reactivated (or already active)")
    @ApiResponse(responseCode = "400", description = "Invalid identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = WRITE_FORBIDDEN, content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found (or the current user is not an active member), or the user is not a member", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{userId}/reactivate")
    public ResponseEntity<OrganizationMemberResponse> reactivateOrganizationMember(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId,
        @Parameter(description = "User identifier of the member", example = "8b2d4c6e-1a3f-4b5d-9e7f-0a1b2c3d4e5f")
        @PathVariable("userId") UUID userId
    ) {
        OrganizationMemberView result = reactivateOrganizationMemberUseCase.execute(new ReactivateOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            authenticatedUser.getUserId(),
            UserId.from(userId)
        ));

        return ResponseEntity.ok(OrganizationMemberResponse.from(result));
    }
}
