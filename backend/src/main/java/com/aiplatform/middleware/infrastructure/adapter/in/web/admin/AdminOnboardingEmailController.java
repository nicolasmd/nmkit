package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import java.util.List;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.aiplatform.middleware.application.port.in.admin.onboarding.create.CreateOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.create.CreateOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.in.admin.onboarding.get.GetOnboardingEmailQuery;
import com.aiplatform.middleware.application.port.in.admin.onboarding.get.GetOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.in.admin.onboarding.list.ListOnboardingEmailsQuery;
import com.aiplatform.middleware.application.port.in.admin.onboarding.list.ListOnboardingEmailsUseCase;
import com.aiplatform.middleware.application.port.in.admin.onboarding.sendtest.SendTestOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.sendtest.SendTestOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.in.admin.onboarding.status.ChangeOnboardingEmailStatusCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.status.ChangeOnboardingEmailStatusUseCase;
import com.aiplatform.middleware.application.port.in.admin.onboarding.status.OnboardingEmailTransition;
import com.aiplatform.middleware.application.port.in.admin.onboarding.update.UpdateOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.admin.onboarding.update.UpdateOnboardingEmailUseCase;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * Onboarding sequence managed by platform administrators. Guarded by URL
 * (ROLE_PLATFORM_ADMIN on /api/admin) and by PlatformAccessPolicy in each use
 * case, like {@link AdminOrganizationController}.
 */
@Tag(name = "Platform administration - onboarding emails", description = "Onboarding email sequence management, reserved to platform administrators")
@RestController
@RequestMapping("/api/admin/onboarding-emails")
public class AdminOnboardingEmailController {

    private static final String PROBLEM = "application/problem+json";
    private static final String CSRF_NOTE = """

        Platform administrators only. Requires an authenticated session \
        and a valid CSRF token (`X-XSRF-TOKEN` header).
        """;

    private final ListOnboardingEmailsUseCase listOnboardingEmailsUseCase;
    private final GetOnboardingEmailUseCase getOnboardingEmailUseCase;
    private final CreateOnboardingEmailUseCase createOnboardingEmailUseCase;
    private final UpdateOnboardingEmailUseCase updateOnboardingEmailUseCase;
    private final ChangeOnboardingEmailStatusUseCase changeOnboardingEmailStatusUseCase;
    private final SendTestOnboardingEmailUseCase sendTestOnboardingEmailUseCase;

    public AdminOnboardingEmailController(
        ListOnboardingEmailsUseCase listOnboardingEmailsUseCase,
        GetOnboardingEmailUseCase getOnboardingEmailUseCase,
        CreateOnboardingEmailUseCase createOnboardingEmailUseCase,
        UpdateOnboardingEmailUseCase updateOnboardingEmailUseCase,
        ChangeOnboardingEmailStatusUseCase changeOnboardingEmailStatusUseCase,
        SendTestOnboardingEmailUseCase sendTestOnboardingEmailUseCase
    ) {
        this.listOnboardingEmailsUseCase = listOnboardingEmailsUseCase;
        this.getOnboardingEmailUseCase = getOnboardingEmailUseCase;
        this.createOnboardingEmailUseCase = createOnboardingEmailUseCase;
        this.updateOnboardingEmailUseCase = updateOnboardingEmailUseCase;
        this.changeOnboardingEmailStatusUseCase = changeOnboardingEmailStatusUseCase;
        this.sendTestOnboardingEmailUseCase = sendTestOnboardingEmailUseCase;
    }

    @Operation(
        summary = "List the onboarding emails",
        description = """
            Returns the onboarding sequence by increasing delay, then name. \
            Archived emails are left out unless `includeArchived=true`.

            Platform administrators only. Requires an authenticated session.
            """
    )
    @ApiResponse(responseCode = "200", description = "The onboarding emails")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "The current user is not a platform administrator", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public ResponseEntity<List<OnboardingEmailResponse>> listOnboardingEmails(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Also list archived emails", example = "false")
        @RequestParam(name = "includeArchived", defaultValue = "false") boolean includeArchived
    ) {
        return ResponseEntity.ok(listOnboardingEmailsUseCase
            .execute(new ListOnboardingEmailsQuery(authenticatedUser.getUserId(), includeArchived))
            .stream()
            .map(OnboardingEmailResponse::from)
            .toList());
    }

    @Operation(
        summary = "Get an onboarding email",
        description = "Platform administrators only. Requires an authenticated session."
    )
    @ApiResponse(responseCode = "200", description = "The onboarding email")
    @ApiResponse(responseCode = "400", description = "Invalid identifier", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "The current user is not a platform administrator", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Onboarding email not found", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{emailId}")
    public ResponseEntity<OnboardingEmailResponse> getOnboardingEmail(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Onboarding email identifier") @PathVariable("emailId") UUID emailId
    ) {
        return ResponseEntity.ok(OnboardingEmailResponse.from(getOnboardingEmailUseCase.execute(
            new GetOnboardingEmailQuery(OnboardingEmailId.from(emailId), authenticatedUser.getUserId()))));
    }

    @Operation(
        summary = "Create an onboarding email",
        description = """
            Adds an email to the onboarding sequence. It starts `PAUSED`: \
            send it to yourself with `/test`, then activate it. The body is \
            cleaned before being stored (see `bodyHtml`); the response shows \
            the stored version. An unknown variable between double braces \
            is refused (`400`).
            """ + CSRF_NOTE
    )
    @ApiResponse(responseCode = "201", description = "Onboarding email created (paused)")
    @ApiResponse(responseCode = "400", description = "Invalid fields, unknown variable, or a body left empty by the cleaning", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<OnboardingEmailResponse> createOnboardingEmail(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Valid @RequestBody OnboardingEmailRequest request
    ) {
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(OnboardingEmailResponse.from(createOnboardingEmailUseCase.execute(
                new CreateOnboardingEmailCommand(authenticatedUser.getUserId(), request.toContent()))));
    }

    @Operation(
        summary = "Update an onboarding email",
        description = """
            Replaces the content and targeting of an email, whatever its \
            status (except archived). Users who already received it do not \
            get it again; a new delay only applies to users not handled yet.
            """ + CSRF_NOTE
    )
    @ApiResponse(responseCode = "200", description = "Onboarding email updated")
    @ApiResponse(responseCode = "400", description = "Invalid fields, unknown variable, or a body left empty by the cleaning", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Onboarding email not found", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The email is archived", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @PutMapping("/{emailId}")
    public ResponseEntity<OnboardingEmailResponse> updateOnboardingEmail(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Onboarding email identifier") @PathVariable("emailId") UUID emailId,
        @Valid @RequestBody OnboardingEmailRequest request
    ) {
        return ResponseEntity.ok(OnboardingEmailResponse.from(updateOnboardingEmailUseCase.execute(
            new UpdateOnboardingEmailCommand(
                OnboardingEmailId.from(emailId), authenticatedUser.getUserId(), request.toContent()))));
    }

    @Operation(
        summary = "Activate an onboarding email",
        description = """
            The email is sent from the next daily run, to the users whose \
            account age falls in its window. No request body.
            """ + CSRF_NOTE
    )
    @ApiResponse(responseCode = "200", description = "Onboarding email active (or already active)")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Onboarding email not found", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The email is archived", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{emailId}/activate")
    public ResponseEntity<OnboardingEmailResponse> activateOnboardingEmail(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Onboarding email identifier") @PathVariable("emailId") UUID emailId
    ) {
        return changeStatus(authenticatedUser, emailId, OnboardingEmailTransition.ACTIVATE);
    }

    @Operation(
        summary = "Pause an onboarding email",
        description = "The email is no longer sent; it stays editable. No request body." + CSRF_NOTE
    )
    @ApiResponse(responseCode = "200", description = "Onboarding email paused (or already paused)")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Onboarding email not found", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The email is archived", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{emailId}/pause")
    public ResponseEntity<OnboardingEmailResponse> pauseOnboardingEmail(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Onboarding email identifier") @PathVariable("emailId") UUID emailId
    ) {
        return changeStatus(authenticatedUser, emailId, OnboardingEmailTransition.PAUSE);
    }

    @Operation(
        summary = "Archive an onboarding email",
        description = """
            Withdraws the email for good: it is no longer sent and can no \
            longer change. It is kept, because the journal of who received \
            it refers to it. No request body.
            """ + CSRF_NOTE
    )
    @ApiResponse(responseCode = "200", description = "Onboarding email archived (or already archived)")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Onboarding email not found", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{emailId}/archive")
    public ResponseEntity<OnboardingEmailResponse> archiveOnboardingEmail(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Onboarding email identifier") @PathVariable("emailId") UUID emailId
    ) {
        return changeStatus(authenticatedUser, emailId, OnboardingEmailTransition.ARCHIVE);
    }

    @Operation(
        summary = "Send an onboarding email to yourself",
        description = """
            Queues the email for the current administrator, whatever its \
            status, with their own first name: a preview of what users get. \
            Nothing is recorded in the onboarding journal. No request body.
            """ + CSRF_NOTE
    )
    @ApiResponse(responseCode = "202", description = "Test email queued")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token, or the current user is not a platform administrator", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Onboarding email not found", content = @Content(mediaType = PROBLEM, schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{emailId}/test")
    public ResponseEntity<Void> sendTestOnboardingEmail(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Parameter(description = "Onboarding email identifier") @PathVariable("emailId") UUID emailId
    ) {
        sendTestOnboardingEmailUseCase.execute(
            new SendTestOnboardingEmailCommand(OnboardingEmailId.from(emailId), authenticatedUser.getUserId()));
        return ResponseEntity.accepted().build();
    }

    private ResponseEntity<OnboardingEmailResponse> changeStatus(
        AuthenticatedUser authenticatedUser,
        UUID emailId,
        OnboardingEmailTransition transition
    ) {
        return ResponseEntity.ok(OnboardingEmailResponse.from(changeOnboardingEmailStatusUseCase.execute(
            new ChangeOnboardingEmailStatusCommand(
                OnboardingEmailId.from(emailId), authenticatedUser.getUserId(), transition))));
    }
}
