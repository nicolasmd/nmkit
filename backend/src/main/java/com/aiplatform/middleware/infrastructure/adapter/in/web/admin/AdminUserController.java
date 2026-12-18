package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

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

import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.get.GetUserQuery;
import com.aiplatform.middleware.application.port.in.admin.user.get.GetUserUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.list.ListUsersQuery;
import com.aiplatform.middleware.application.port.in.admin.user.list.ListUsersUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.platformadmin.GrantPlatformAdminUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.platformadmin.RevokePlatformAdminUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.suspend.SuspendUserUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.unsuspend.UnsuspendUserUseCase;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.domain.user.UserStatus;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * Platform administration of users and platform administrators. Guarded by
 * URL (ROLE_PLATFORM_ADMIN) and by PlatformAccessPolicy in each use case.
 */
@Tag(name = "Platform administration - users", description = "User and platform administrator management, reserved to platform administrators")
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private static final String WRITE_ACCESS = """

        Platform administrators only. Requires an authenticated session \
        and a valid CSRF token (`X-XSRF-TOKEN` header).
        """;

    private final ListUsersUseCase listUsersUseCase;
    private final GetUserUseCase getUserUseCase;
    private final SuspendUserUseCase suspendUserUseCase;
    private final UnsuspendUserUseCase unsuspendUserUseCase;
    private final GrantPlatformAdminUseCase grantPlatformAdminUseCase;
    private final RevokePlatformAdminUseCase revokePlatformAdminUseCase;

    public AdminUserController(
        ListUsersUseCase listUsersUseCase,
        GetUserUseCase getUserUseCase,
        SuspendUserUseCase suspendUserUseCase,
        UnsuspendUserUseCase unsuspendUserUseCase,
        GrantPlatformAdminUseCase grantPlatformAdminUseCase,
        RevokePlatformAdminUseCase revokePlatformAdminUseCase
    ) {
        this.listUsersUseCase = listUsersUseCase;
        this.getUserUseCase = getUserUseCase;
        this.suspendUserUseCase = suspendUserUseCase;
        this.unsuspendUserUseCase = unsuspendUserUseCase;
        this.grantPlatformAdminUseCase = grantPlatformAdminUseCase;
        this.revokePlatformAdminUseCase = revokePlatformAdminUseCase;
    }

    @Operation(
        summary = "List and search users",
        description = """
            Returns the users of the platform, newest first, one page at a time. \
            `q` searches (case-insensitive, "contains") the email, first name \
            and last name; `status` and `platformAdmin=true` narrow the list.

            Platform administrators only. Requires an authenticated session.
            """
    )
    @ApiResponse(responseCode = "200", description = "One page of users")
    @ApiResponse(responseCode = "400", description = "Invalid filter, page or size", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "The current user is not a platform administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public ResponseEntity<UserPageResponse> listUsers(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Text searched in email, first name and last name (at most 100 characters)", example = "doe")
        @RequestParam(name = "q", required = false) @Size(max = ListUsersQuery.MAX_TEXT_LENGTH) String q,
        @Parameter(description = "Only users with this status", example = "SUSPENDED")
        @RequestParam(name = "status", required = false) UserStatus status,
        @Parameter(description = "Only platform administrators", example = "false")
        @RequestParam(name = "platformAdmin", defaultValue = "false") boolean platformAdmin,
        @Parameter(description = "Zero-based page index", example = "0")
        @RequestParam(name = "page", defaultValue = "0") @Min(0) int page,
        @Parameter(description = "Page size (1 to 100)", example = "20")
        @RequestParam(name = "size", defaultValue = "20") @Min(1) @Max(ListUsersQuery.MAX_SIZE) int size
    ) {
        return ResponseEntity.ok(UserPageResponse.from(listUsersUseCase.execute(new ListUsersQuery(
            authenticatedUser.getUserId(),
            Optional.ofNullable(q),
            Optional.ofNullable(status),
            platformAdmin,
            page,
            size))));
    }

    @Operation(
        summary = "Get a user",
        description = """
            Returns the user, their status and their organizations (active or \
            not, with their role). The history of what happened to the account \
            is in the audit log: `GET /api/admin/audit-events?targetType=USER&targetId={userId}`.

            Platform administrators only. Requires an authenticated session.
            """
    )
    @ApiResponse(responseCode = "200", description = "The user")
    @ApiResponse(responseCode = "400", description = "Invalid user identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "The current user is not a platform administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{userId}")
    public ResponseEntity<UserDetailResponse> getUser(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "User identifier", example = "0b8f0e8a-3c3e-4b8e-9d2f-1c2b3a4d5e6f")
        @PathVariable("userId") UUID userId
    ) {
        return ResponseEntity.ok(UserDetailResponse.from(getUserUseCase.execute(
            new GetUserQuery(UserId.from(userId), authenticatedUser.getUserId()))));
    }

    @Operation(
        summary = "Suspend a user",
        description = """
            Sets the account to `SUSPENDED`: the user can no longer log in, \
            their open sessions end on their next request (`401`), they \
            receive no onboarding email and cannot reset their password. \
            They are told by email. Their organization memberships are kept. \
            Suspending a suspended user changes nothing (no email). No request body.

            `409` when suspending yourself (`Cannot act on yourself`), the \
            last active platform administrator (`Last active administrator`) \
            or a closed account (`Account not active`).
            """ + WRITE_ACCESS
    )
    @ApiResponse(responseCode = "200", description = "User suspended (or already suspended)")
    @ApiResponse(responseCode = "400", description = "Invalid user identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Refused by a safety rule", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{userId}/suspend")
    public ResponseEntity<UserDetailResponse> suspendUser(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "User identifier", example = "0b8f0e8a-3c3e-4b8e-9d2f-1c2b3a4d5e6f")
        @PathVariable("userId") UUID userId
    ) {
        return ResponseEntity.ok(UserDetailResponse.from(suspendUserUseCase.execute(command(userId, authenticatedUser))));
    }

    @Operation(
        summary = "Lift the suspension of a user",
        description = """
            Sets a `SUSPENDED` account back to `ACTIVE`; the user is told by \
            email and can log in again. An account that is not suspended is \
            left unchanged (no email). No request body.
            """ + WRITE_ACCESS
    )
    @ApiResponse(responseCode = "200", description = "Suspension lifted (or the user was not suspended)")
    @ApiResponse(responseCode = "400", description = "Invalid user identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{userId}/unsuspend")
    public ResponseEntity<UserDetailResponse> unsuspendUser(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "User identifier", example = "0b8f0e8a-3c3e-4b8e-9d2f-1c2b3a4d5e6f")
        @PathVariable("userId") UUID userId
    ) {
        return ResponseEntity.ok(UserDetailResponse.from(unsuspendUserUseCase.execute(command(userId, authenticatedUser))));
    }

    @Operation(
        summary = "Make a user platform administrator",
        description = """
            Grants the platform administrator role to an active user, who is \
            told by email. Their current session is closed: the role applies \
            from their next login. Already administrator: nothing changes \
            (no email). No request body.

            `409` (`Account not active`) for a suspended or closed account.
            """ + WRITE_ACCESS
    )
    @ApiResponse(responseCode = "200", description = "The user is platform administrator")
    @ApiResponse(responseCode = "400", description = "Invalid user identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Account not active", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{userId}/platform-admin")
    public ResponseEntity<UserDetailResponse> grantPlatformAdmin(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "User identifier", example = "0b8f0e8a-3c3e-4b8e-9d2f-1c2b3a4d5e6f")
        @PathVariable("userId") UUID userId
    ) {
        return ResponseEntity.ok(UserDetailResponse.from(grantPlatformAdminUseCase.execute(command(userId, authenticatedUser))));
    }

    @Operation(
        summary = "Remove the platform administrator role",
        description = """
            Removes the role; the user is told by email and their session is \
            closed. Their account stays usable. Not administrator: nothing \
            changes (no email).

            `409` when removing your own role (`Cannot act on yourself`) or \
            the last active platform administrator (`Last active administrator`).
            """ + WRITE_ACCESS
    )
    @ApiResponse(responseCode = "200", description = "The user is no longer platform administrator")
    @ApiResponse(responseCode = "400", description = "Invalid user identifier", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "User not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Refused by a safety rule", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @DeleteMapping("/{userId}/platform-admin")
    public ResponseEntity<UserDetailResponse> revokePlatformAdmin(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "User identifier", example = "0b8f0e8a-3c3e-4b8e-9d2f-1c2b3a4d5e6f")
        @PathVariable("userId") UUID userId
    ) {
        return ResponseEntity.ok(UserDetailResponse.from(revokePlatformAdminUseCase.execute(command(userId, authenticatedUser))));
    }

    private static AdminUserCommand command(UUID userId, AuthenticatedUser authenticatedUser) {
        return new AdminUserCommand(UserId.from(userId), authenticatedUser.getUserId());
    }
}
