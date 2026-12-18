package com.aiplatform.middleware.infrastructure.adapter.in.web.invitation;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.aiplatform.middleware.application.port.in.organization.invitation.OrganizationInvitationView;
import com.aiplatform.middleware.application.port.in.organization.invitation.accept.AcceptOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.organization.invitation.accept.AcceptOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.in.organization.invitation.create.CreateOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.organization.invitation.create.CreateOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.in.organization.invitation.list.GetOrganizationInvitationsQuery;
import com.aiplatform.middleware.application.port.in.organization.invitation.list.GetOrganizationInvitationsUseCase;
import com.aiplatform.middleware.application.port.in.organization.invitation.lookup.LookupOrganizationInvitationQuery;
import com.aiplatform.middleware.application.port.in.organization.invitation.lookup.LookupOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.in.organization.invitation.revoke.RevokeOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.organization.invitation.revoke.RevokeOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitationId;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.infrastructure.adapter.in.web.membership.OrganizationMemberResponse;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Invitations by email. Administrators manage them under
 * {@code /api/organizations/{id}/invitations}; the invited person uses the
 * link token under {@code /api/invitations}.
 */
@Tag(name = "Organization invitations", description = "Invitations by email to join an organization")
@RestController
public class OrganizationInvitationController {

    /** Public: the invited person may open the link before logging in or signing up. */
    public static final String LOOKUP_PATH = "/api/invitations/lookup";

    private static final String ADMIN_WRITE_RULES = """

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

    private static final String WRITE_FORBIDDEN = "Missing or invalid CSRF token, or the current user is not an administrator of the organization, or the organization is suspended by the platform, or the current user's email is not verified";

    private final CreateOrganizationInvitationUseCase createOrganizationInvitationUseCase;
    private final GetOrganizationInvitationsUseCase getOrganizationInvitationsUseCase;
    private final RevokeOrganizationInvitationUseCase revokeOrganizationInvitationUseCase;
    private final LookupOrganizationInvitationUseCase lookupOrganizationInvitationUseCase;
    private final AcceptOrganizationInvitationUseCase acceptOrganizationInvitationUseCase;

    public OrganizationInvitationController(
        CreateOrganizationInvitationUseCase createOrganizationInvitationUseCase,
        GetOrganizationInvitationsUseCase getOrganizationInvitationsUseCase,
        RevokeOrganizationInvitationUseCase revokeOrganizationInvitationUseCase,
        LookupOrganizationInvitationUseCase lookupOrganizationInvitationUseCase,
        AcceptOrganizationInvitationUseCase acceptOrganizationInvitationUseCase
    ) {
        this.createOrganizationInvitationUseCase = createOrganizationInvitationUseCase;
        this.getOrganizationInvitationsUseCase = getOrganizationInvitationsUseCase;
        this.revokeOrganizationInvitationUseCase = revokeOrganizationInvitationUseCase;
        this.lookupOrganizationInvitationUseCase = lookupOrganizationInvitationUseCase;
        this.acceptOrganizationInvitationUseCase = acceptOrganizationInvitationUseCase;
    }

    @Operation(
        summary = "Invite an email address to an organization",
        description = """
            Sends an invitation email with a link valid for 7 days. The \
            address may or may not have an account: the response is the same \
            in both cases.

            Inviting an address that already has a pending invitation \
            replaces it: the previous link stops working and a new email is \
            sent. Inviting a user who is already a member (active or \
            suspended) returns `409`.
            """ + ADMIN_WRITE_RULES
    )
    @ApiResponse(responseCode = "201", description = "Invitation created and email queued")
    @ApiResponse(responseCode = "400", description = "Invalid request body, email or unknown role", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = WRITE_FORBIDDEN, content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found, or the current user is not an active member", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The user with this email is already a member of the organization", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/api/organizations/{organizationId}/invitations")
    public ResponseEntity<OrganizationInvitationResponse> createOrganizationInvitation(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId,
        @Valid @RequestBody CreateOrganizationInvitationRequest request
    ) {
        OrganizationInvitationView result = createOrganizationInvitationUseCase.execute(
            new CreateOrganizationInvitationCommand(
                OrganizationId.from(organizationId),
                authenticatedUser.getUserId(),
                request.email(),
                request.role()
            ));

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(OrganizationInvitationResponse.from(result));
    }

    @Operation(
        summary = "List the pending invitations of an organization",
        description = """
            Returns the invitations not yet accepted nor revoked, newest \
            first. Expired ones are included with `expired: true`, so they \
            can be sent again.

            Only active `ADMIN` members can do this, also on a suspended \
            organization. Other active members get `403`; non-members and \
            suspended members get `404`.

            Requires an authenticated session.
            """
    )
    @ApiResponse(responseCode = "200", description = "Invitations retrieved (possibly empty)")
    @ApiResponse(responseCode = "400", description = "Invalid organization identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "The current user is not an administrator of the organization", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found, or the current user is not an active member", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/api/organizations/{organizationId}/invitations")
    public ResponseEntity<GetOrganizationInvitationsResponse> getOrganizationInvitations(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId
    ) {
        List<OrganizationInvitationView> result = getOrganizationInvitationsUseCase.execute(
            new GetOrganizationInvitationsQuery(OrganizationId.from(organizationId), authenticatedUser.getUserId()));

        return ResponseEntity.ok(GetOrganizationInvitationsResponse.from(result));
    }

    @Operation(
        summary = "Revoke an invitation",
        description = """
            Revokes a pending invitation: its link stops working. Revoking \
            an invitation that is already accepted or revoked changes nothing.
            """ + ADMIN_WRITE_RULES
    )
    @ApiResponse(responseCode = "204", description = "Invitation revoked (or no longer pending)")
    @ApiResponse(responseCode = "400", description = "Invalid identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = WRITE_FORBIDDEN, content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Organization not found (or the current user is not an active member), or invitation not found in this organization", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @DeleteMapping("/api/organizations/{organizationId}/invitations/{invitationId}")
    public ResponseEntity<Void> revokeOrganizationInvitation(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Organization identifier", example = "3f1c2b7e-8a4d-4e2b-9c1a-5d6e7f8a9b0c")
        @PathVariable("organizationId") UUID organizationId,
        @Parameter(description = "Invitation identifier", example = "5a7c9e1b-2d4f-4a6b-8c0d-1e2f3a4b5c6d")
        @PathVariable("invitationId") UUID invitationId
    ) {
        revokeOrganizationInvitationUseCase.execute(new RevokeOrganizationInvitationCommand(
            OrganizationId.from(organizationId),
            authenticatedUser.getUserId(),
            OrganizationInvitationId.from(invitationId)
        ));

        return ResponseEntity.noContent().build();
    }

    @Operation(
        summary = "Describe an invitation from its link",
        description = """
            Returns who invites, to which organization, and which email \
            address must accept, so the front end can offer to log in or to \
            sign up with that address.

            Public: no session needed, the token of the link is the proof. \
            Requires a valid CSRF token (`X-XSRF-TOKEN` header, from \
            `GET /api/auth/csrf`).
            """
    )
    @ApiResponse(responseCode = "200", description = "Invitation is pending and valid")
    @ApiResponse(responseCode = "400", description = "Unknown, revoked or already accepted invitation (title `Invalid invitation`), or expired (title `Invitation expired`)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping(LOOKUP_PATH)
    public ResponseEntity<OrganizationInvitationDetailsResponse> lookupOrganizationInvitation(
        @Valid @RequestBody InvitationTokenRequest request
    ) {
        return ResponseEntity.ok(OrganizationInvitationDetailsResponse.from(
            lookupOrganizationInvitationUseCase.execute(new LookupOrganizationInvitationQuery(request.token()))));
    }

    @Operation(
        summary = "Accept an invitation",
        description = """
            The current user joins the organization with the invited role. \
            The email address of their account must be the invited one: \
            otherwise `403` with the title `Invitation for another email`.

            Accepting proves the user owns the address: if their email was \
            not verified yet, it becomes verified. Accepting again an \
            invitation the user already accepted returns their membership.

            A suspended organization cannot be joined: `403` with the title \
            `Organization suspended`.

            Requires an authenticated session and a valid CSRF token \
            (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "200", description = "Invitation accepted: membership of the current user")
    @ApiResponse(responseCode = "400", description = "Unknown, revoked or already accepted invitation (title `Invalid invitation`), or expired (title `Invitation expired`)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, invitation sent to another email, or organization suspended", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/api/invitations/accept")
    public ResponseEntity<OrganizationMemberResponse> acceptOrganizationInvitation(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Valid @RequestBody InvitationTokenRequest request
    ) {
        OrganizationMemberView result = acceptOrganizationInvitationUseCase.execute(
            new AcceptOrganizationInvitationCommand(request.token(), authenticatedUser.getUserId()));

        return ResponseEntity.ok(OrganizationMemberResponse.from(result));
    }
}
