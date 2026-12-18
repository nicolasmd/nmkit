package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.aiplatform.middleware.application.port.in.user.changepassword.ChangePasswordCommand;
import com.aiplatform.middleware.application.port.in.user.changepassword.ChangePasswordUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserResult;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.in.user.emailchange.confirm.ConfirmEmailChangeCommand;
import com.aiplatform.middleware.application.port.in.user.emailchange.confirm.ConfirmEmailChangeUseCase;
import com.aiplatform.middleware.application.port.in.user.emailchange.request.RequestEmailChangeCommand;
import com.aiplatform.middleware.application.port.in.user.emailchange.request.RequestEmailChangeUseCase;
import com.aiplatform.middleware.application.port.in.user.emailpreferences.UpdateEmailPreferencesCommand;
import com.aiplatform.middleware.application.port.in.user.emailpreferences.UpdateEmailPreferencesUseCase;
import com.aiplatform.middleware.application.port.in.user.getcurrent.GetCurrentUserQuery;
import com.aiplatform.middleware.application.port.in.user.getcurrent.GetCurrentUserResult;
import com.aiplatform.middleware.application.port.in.user.getcurrent.GetCurrentUserUseCase;
import com.aiplatform.middleware.application.port.in.user.login.LoginThrottleUseCase;
import com.aiplatform.middleware.application.port.in.user.passwordreset.request.RequestPasswordResetCommand;
import com.aiplatform.middleware.application.port.in.user.passwordreset.request.RequestPasswordResetUseCase;
import com.aiplatform.middleware.application.port.in.user.passwordreset.reset.ResetPasswordCommand;
import com.aiplatform.middleware.application.port.in.user.passwordreset.reset.ResetPasswordUseCase;
import com.aiplatform.middleware.application.port.in.user.resendverification.ResendEmailVerificationCommand;
import com.aiplatform.middleware.application.port.in.user.resendverification.ResendEmailVerificationUseCase;
import com.aiplatform.middleware.application.port.in.user.update.UpdateUserCommand;
import com.aiplatform.middleware.application.port.in.user.update.UpdateUserResult;
import com.aiplatform.middleware.application.port.in.user.update.UpdateUserUseCase;
import com.aiplatform.middleware.application.port.in.user.verifyemail.VerifyEmailCommand;
import com.aiplatform.middleware.application.port.in.user.verifyemail.VerifyEmailUseCase;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

@Tag(name = "Authentication", description = "Registration, login, current user profile, password and email address endpoints")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public static final String FORGOT_PASSWORD_PATH = "/api/auth/password/forgot";
    public static final String RESET_PASSWORD_PATH = "/api/auth/password/reset";
    public static final String CONFIRM_EMAIL_CHANGE_PATH = "/api/auth/email/confirm";

    private final CreateUserUseCase createUserUseCase;
    private final GetCurrentUserUseCase getCurrentUserUseCase;
    private final UpdateUserUseCase updateUserUseCase;
    private final ChangePasswordUseCase changePasswordUseCase;
    private final VerifyEmailUseCase verifyEmailUseCase;
    private final ResendEmailVerificationUseCase resendEmailVerificationUseCase;
    private final UpdateEmailPreferencesUseCase updateEmailPreferencesUseCase;
    private final LoginThrottleUseCase loginThrottleUseCase;
    private final RequestPasswordResetUseCase requestPasswordResetUseCase;
    private final ResetPasswordUseCase resetPasswordUseCase;
    private final RequestEmailChangeUseCase requestEmailChangeUseCase;
    private final ConfirmEmailChangeUseCase confirmEmailChangeUseCase;
    private final AuthenticationManager authenticationManager;
    private final SessionAuthenticator sessionAuthenticator;

    public AuthController(
        CreateUserUseCase createUserUseCase,
        GetCurrentUserUseCase getCurrentUserUseCase,
        UpdateUserUseCase updateUserUseCase,
        ChangePasswordUseCase changePasswordUseCase,
        VerifyEmailUseCase verifyEmailUseCase,
        ResendEmailVerificationUseCase resendEmailVerificationUseCase,
        UpdateEmailPreferencesUseCase updateEmailPreferencesUseCase,
        LoginThrottleUseCase loginThrottleUseCase,
        RequestPasswordResetUseCase requestPasswordResetUseCase,
        ResetPasswordUseCase resetPasswordUseCase,
        RequestEmailChangeUseCase requestEmailChangeUseCase,
        ConfirmEmailChangeUseCase confirmEmailChangeUseCase,
        AuthenticationManager authenticationManager,
        SessionAuthenticator sessionAuthenticator
    ) {
        this.createUserUseCase = createUserUseCase;
        this.getCurrentUserUseCase = getCurrentUserUseCase;
        this.updateUserUseCase = updateUserUseCase;
        this.changePasswordUseCase = changePasswordUseCase;
        this.verifyEmailUseCase = verifyEmailUseCase;
        this.resendEmailVerificationUseCase = resendEmailVerificationUseCase;
        this.updateEmailPreferencesUseCase = updateEmailPreferencesUseCase;
        this.loginThrottleUseCase = loginThrottleUseCase;
        this.requestPasswordResetUseCase = requestPasswordResetUseCase;
        this.resetPasswordUseCase = resetPasswordUseCase;
        this.requestEmailChangeUseCase = requestEmailChangeUseCase;
        this.confirmEmailChangeUseCase = confirmEmailChangeUseCase;
        this.authenticationManager = authenticationManager;
        this.sessionAuthenticator = sessionAuthenticator;
    }

    @Operation(
        summary = "Register a new user",
        description = """
            Creates an active user account with the given email, name and password.
            The email is normalized (trimmed, lower-cased).

            A verification email is sent to the address. Until the link is used, \
            the user can log in but some actions (creating an organization, \
            adding members) are refused with `403 Email not verified`.

            Marketing emails (onboarding sequence, from the day after signup) \
            are sent unless the user opts out, from the link in each email or \
            with PUT /api/auth/me/email-preferences.

            Requires a valid CSRF token (see GET /api/auth/csrf).
            """
    )
    @ApiResponse(responseCode = "201", description = "User created")
    @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "An account already exists for this email", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/register")
    public ResponseEntity<CreateUserResponse> register(
        @Valid @RequestBody CreateUserRequest request
    ) {
        CreateUserCommand command = new CreateUserCommand(
            request.email(),
            request.firstName(),
            request.lastName(),
            request.password()
        );

        CreateUserResult result = this.createUserUseCase.execute(command);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(CreateUserResponse.from(result));
    }

    @Operation(
        summary = "Log in",
        description = """
            Authenticates the user with email and password and opens a session.
            The session is kept in the session cookie returned by the server.

            Failed logins are limited, per email typed and per client IP address \
            (`app.security.login.*` properties; by default 5 failures for an email \
            or 20 for an IP address within 15 minutes). Once the limit is reached, \
            the email or the IP address is locked for a while (15 minutes by default): \
            every login is refused with `429` and a `Retry-After` header (seconds), \
            even with the right password. An unknown email is locked the same way. \
            A successful login, or a password reset, clears the failures of the email.

            The session stays valid while the account is unchanged: it is closed \
            once the password or the email address changes (from another session \
            or by reset), or when the account is deactivated.

            Requires a valid CSRF token (see GET /api/auth/csrf).
            """
    )
    @ApiResponse(responseCode = "200", description = "Authenticated, session opened")
    @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Invalid credentials or disabled account", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Too many failed logins for this email or from this IP address", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
        @Valid @RequestBody LoginRequest request,
        HttpServletRequest httpRequest,
        HttpServletResponse httpResponse
    ) {
        String ipAddress = httpRequest.getRemoteAddr();

        // Before the password check: while locked, even the right password is refused
        this.loginThrottleUseCase.ensureAllowed(request.email(), ipAddress);

        Authentication authenticated;
        try {
            authenticated = this.authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
            );
        } catch (BadCredentialsException exception) {
            // Wrong password or unknown email (Spring reports both the same way).
            // A disabled account is not counted: its password is not checked.
            this.loginThrottleUseCase.recordFailure(request.email(), ipAddress);
            throw exception;
        }

        this.loginThrottleUseCase.recordSuccess(request.email());
        this.sessionAuthenticator.establish(authenticated, httpRequest, httpResponse);

        return ResponseEntity.ok(
            new LoginResponse(authenticated.getName())
        );
    }

    @Operation(
        summary = "Get current authenticated user",
        description = """
            Returns the profile of the currently authenticated user. \
            `emailVerified` tells whether the email address has been confirmed \
            (the frontend shows a reminder while it is `false`). \
            `marketingEmails` tells whether the user receives marketing emails \
            (onboarding sequence); `true` unless they unsubscribed. \
            `platformAdmin` tells whether the user is a platform administrator \
            (the frontend shows the administration area); the role is never \
            granted through this API, see `PLATFORM_ADMIN_EMAIL`.
            """
    )
    @ApiResponse(responseCode = "200", description = "User retrieved")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/me")
    public ResponseEntity<GetCurrentUserResult> getCurrentUser(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser
    ) {
        GetCurrentUserQuery query = new GetCurrentUserQuery(
            authenticatedUser.getUserId()
        );

        return ResponseEntity.ok(
            this.getCurrentUserUseCase.execute(query)
        );
    }

    @Operation(
        summary = "Update current user profile",
        description = """
            Updates the first and last name of the currently authenticated user. \
            The user is always taken from the session, never from the request body.

            Requires a valid CSRF token (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "200", description = "User updated")
    @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PatchMapping("/me")
    public ResponseEntity<UpdateUserResponse> updateCurrentUser(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Valid @RequestBody UpdateUserRequest request
    ) {
        UpdateUserCommand command = new UpdateUserCommand(
            authenticatedUser.getUserId(),
            request.firstName(),
            request.lastName()
        );

        UpdateUserResult result = this.updateUserUseCase.execute(command);

        return ResponseEntity.ok(UpdateUserResponse.from(result));
    }

    @Operation(
        summary = "Change current user password",
        description = """
            Changes the password of the currently authenticated user. \
            The current password must be provided and must match; \
            the new password must contain at least 12 characters.

            The current session stays open (under a new session id); the other \
            sessions of the user are closed. A security notice is sent by email, \
            and the password reset links not used yet stop working.

            Requires a valid CSRF token (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "204", description = "Password changed")
    @ApiResponse(responseCode = "400", description = "Invalid request body or incorrect current password", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/me/password")
    public ResponseEntity<Void> changePassword(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Valid @RequestBody ChangePasswordRequest request,
        HttpServletRequest httpRequest,
        HttpServletResponse httpResponse
    ) {
        ChangePasswordCommand command = new ChangePasswordCommand(
            authenticatedUser.getUserId(),
            request.currentPassword(),
            request.newPassword()
        );

        this.changePasswordUseCase.execute(command);

        // The current session takes the new password; the others are rejected
        // at their next request (SessionRevalidationFilter)
        this.sessionAuthenticator.refresh(authenticatedUser.getUsername(), httpRequest, httpResponse);

        return ResponseEntity.noContent().build();
    }

    @Operation(
        summary = "Request a password reset",
        description = """
            Sends a password reset link (`<frontend>/reset-password?token=...`) to \
            the address, if an active account exists for it. Public.

            Always answers `202`, whether an account exists or not, so that it \
            cannot be used to find out which emails have an account. For the same \
            reason, a request less than a minute after the previous link is \
            silently ignored (no `429`).

            The link is valid 1 hour (`app.password-reset.token-validity`) and only \
            the latest one sent works.

            Requires a valid CSRF token (see GET /api/auth/csrf).
            """
    )
    @ApiResponse(responseCode = "202", description = "Request accepted (an email is sent if the account exists)")
    @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/password/forgot")
    public ResponseEntity<Void> forgotPassword(
        @Valid @RequestBody ForgotPasswordRequest request
    ) {
        this.requestPasswordResetUseCase.execute(new RequestPasswordResetCommand(request.email()));

        // Accepted: the email (if any) is queued (outbox), not sent yet
        return ResponseEntity.accepted().build();
    }

    @Operation(
        summary = "Reset the password",
        description = """
            Sets a new password (at least 12 characters) with the token of the \
            reset link. Public: the token identifies the user.

            On success:
            - every session of the user is closed; they log in with the new \
            password (no automatic login);
            - the email address is marked verified (the link was received there);
            - the login lock of the email, if any, is lifted;
            - a security notice is sent by email.

            Requires a valid CSRF token (see GET /api/auth/csrf).
            """
    )
    @ApiResponse(responseCode = "204", description = "Password changed")
    @ApiResponse(responseCode = "400", description = "Invalid request body, or token unknown/used/replaced (`Invalid password reset token`) or expired (`Password reset token expired`)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/password/reset")
    public ResponseEntity<Void> resetPassword(
        @Valid @RequestBody ResetPasswordRequest request
    ) {
        this.resetPasswordUseCase.execute(new ResetPasswordCommand(request.token(), request.newPassword()));

        return ResponseEntity.noContent().build();
    }

    @Operation(
        summary = "Request an email address change",
        description = """
            Sends a confirmation link (`<frontend>/confirm-email-change?token=...`) \
            to the new address. The account keeps its current address until the \
            link is used (POST /api/auth/email/confirm). The current password is \
            required.

            The link is valid 24 hours (`app.email-change.token-validity`) and only \
            the latest request can be confirmed. At most one request per minute: \
            otherwise `429` with a `Retry-After` header (seconds).

            Requires an authenticated session and a valid CSRF token \
            (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "202", description = "Confirmation email queued to the new address")
    @ApiResponse(responseCode = "400", description = "Invalid request body, incorrect current password, or new address identical to the current one", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "An account already exists for the new address", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "An email change was requested less than a minute ago", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/me/email")
    public ResponseEntity<Void> requestEmailChange(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Valid @RequestBody ChangeEmailRequest request
    ) {
        this.requestEmailChangeUseCase.execute(new RequestEmailChangeCommand(
            authenticatedUser.getUserId(),
            request.newEmail(),
            request.currentPassword()
        ));

        // Accepted: the email is queued (outbox), not sent yet
        return ResponseEntity.accepted().build();
    }

    @Operation(
        summary = "Confirm an email address change",
        description = """
            Replaces the address of the account with the one the link was sent to. \
            Public: the link may be opened on another device, the token identifies \
            the user.

            On success:
            - the new address is marked verified;
            - a security notice is sent to the previous address;
            - every session of the user is closed; they log in with the new address.

            Requires a valid CSRF token (see GET /api/auth/csrf).
            """
    )
    @ApiResponse(responseCode = "204", description = "Email address changed")
    @ApiResponse(responseCode = "400", description = "Missing token, or token unknown/used/replaced (`Invalid email change token`) or expired (`Email change token expired`)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Another account took the new address in the meantime", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/email/confirm")
    public ResponseEntity<Void> confirmEmailChange(
        @Valid @RequestBody ConfirmEmailChangeRequest request
    ) {
        this.confirmEmailChangeUseCase.execute(new ConfirmEmailChangeCommand(request.token()));

        return ResponseEntity.noContent().build();
    }

    @Operation(
        summary = "Verify email address",
        description = """
            Confirms the email address with the token of the link received by email \
            (`<frontend>/verify-email?token=...`). Public: the user does not need \
            to be logged in, the token identifies them.

            The link is valid 24 hours and only the latest one sent works. \
            Idempotent: once the address is verified, any of its links returns `204`.

            Requires a valid CSRF token (see GET /api/auth/csrf).
            """
    )
    @ApiResponse(responseCode = "204", description = "Email verified (or already verified)")
    @ApiResponse(responseCode = "400", description = "Missing token, or token unknown/replaced (`Invalid verification token`) or expired (`Verification token expired`)", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/verify-email")
    public ResponseEntity<Void> verifyEmail(
        @Valid @RequestBody VerifyEmailRequest request
    ) {
        this.verifyEmailUseCase.execute(new VerifyEmailCommand(request.token()));

        return ResponseEntity.noContent().build();
    }

    @Operation(
        summary = "Resend the verification email",
        description = """
            Sends a new verification email to the current user. Links sent before \
            stop working. At most one email per minute: otherwise `429` with a \
            `Retry-After` header (seconds).

            Requires an authenticated session and a valid CSRF token \
            (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "202", description = "Verification email queued")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "The email address is already verified", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "A verification email was sent less than a minute ago", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/me/verify-email/resend")
    public ResponseEntity<Void> resendEmailVerification(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser
    ) {
        this.resendEmailVerificationUseCase.execute(
            new ResendEmailVerificationCommand(authenticatedUser.getUserId())
        );

        // Accepted: the email is queued (outbox), not sent yet
        return ResponseEntity.accepted().build();
    }

    @Operation(
        summary = "Update email preferences",
        description = """
            Chooses whether the current user receives marketing emails \
            (onboarding sequence). Transactional emails (verification, security) \
            are always sent. Idempotent.

            Requires an authenticated session and a valid CSRF token \
            (`X-XSRF-TOKEN` header).
            """
    )
    @ApiResponse(responseCode = "204", description = "Preferences saved")
    @ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "Missing or invalid CSRF token", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PutMapping("/me/email-preferences")
    public ResponseEntity<Void> updateEmailPreferences(
        @AuthenticationPrincipal AuthenticatedUser authenticatedUser,
        @Valid @RequestBody UpdateEmailPreferencesRequest request
    ) {
        this.updateEmailPreferencesUseCase.execute(new UpdateEmailPreferencesCommand(
            authenticatedUser.getUserId(),
            request.marketingEmails()
        ));

        return ResponseEntity.noContent().build();
    }
}
