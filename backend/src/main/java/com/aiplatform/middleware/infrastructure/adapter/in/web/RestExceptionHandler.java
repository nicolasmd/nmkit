package com.aiplatform.middleware.infrastructure.adapter.in.web;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.aiplatform.middleware.application.port.in.admin.PlatformAccessDeniedException;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailArchivedException;
import com.aiplatform.middleware.application.port.in.admin.onboarding.OnboardingEmailNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.CannotSuspendYourselfException;
import com.aiplatform.middleware.application.port.in.organization.InvalidOrganizationInvitationException;
import com.aiplatform.middleware.application.port.in.organization.InvitationEmailMismatchException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationInvitationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.LastOrganizationAdministratorException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationMemberNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationAccessDeniedException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationMembershipAlreadyExistsException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationSuspendedException;
import com.aiplatform.middleware.application.port.in.user.EmailAlreadyUsedException;
import com.aiplatform.middleware.application.port.in.user.EmailAlreadyVerifiedException;
import com.aiplatform.middleware.application.port.in.user.EmailNotVerifiedException;
import com.aiplatform.middleware.application.port.in.user.EmailChangeRequestTooSoonException;
import com.aiplatform.middleware.application.port.in.user.EmailUnchangedException;
import com.aiplatform.middleware.application.port.in.user.EmailVerificationResendTooSoonException;
import com.aiplatform.middleware.application.port.in.user.InvalidEmailChangeTokenException;
import com.aiplatform.middleware.application.port.in.user.InvalidPasswordResetTokenException;
import com.aiplatform.middleware.application.port.in.user.TooManyLoginAttemptsException;
import com.aiplatform.middleware.application.port.in.user.InvalidEmailVerificationTokenException;
import com.aiplatform.middleware.application.port.in.user.InvalidCurrentPasswordException;
import com.aiplatform.middleware.application.port.in.user.InvalidUnsubscribeTokenException;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.in.admin.user.PlatformAdminRuleViolationException;
import com.aiplatform.middleware.domain.onboarding.InvalidOnboardingEmailException;

/**
 * Translates every API error into an RFC 9457 problem response
 * ({@code application/problem+json}).
 * <p>
 * Spring MVC exceptions (validation, unreadable body, unsupported method...)
 * are handled by {@link ResponseEntityExceptionHandler}. Spring Security
 * exceptions raised in the filter chain are forwarded here by
 * {@code SecurityProblemDetailHandler}.
 */
@RestControllerAdvice
public class RestExceptionHandler extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
        MethodArgumentNotValidException exception,
        HttpHeaders headers,
        HttpStatusCode status,
        WebRequest request
    ) {
        ProblemDetail problem = exception.getBody();
        problem.setTitle("Invalid request");
        problem.setDetail("One or more fields are invalid.");

        List<Map<String, String>> errors = exception.getBindingResult()
            .getFieldErrors()
            .stream()
            .map(RestExceptionHandler::toError)
            .toList();
        problem.setProperty("errors", errors);

        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    private static Map<String, String> toError(FieldError error) {
        return Map.of(
            "field", error.getField(),
            "message", String.valueOf(error.getDefaultMessage())
        );
    }

    @ExceptionHandler(EmailAlreadyUsedException.class)
    public ProblemDetail handleEmailAlreadyUsed(EmailAlreadyUsedException exception) {
        return problem(
            HttpStatus.CONFLICT,
            "Email already used",
            "An account already exists for this email."
        );
    }

    /**
     * Wrong current password when changing it. Mapped to 400, not 401:
     * the session is still valid, only the submitted value is wrong.
     */
    @ExceptionHandler(InvalidCurrentPasswordException.class)
    public ProblemDetail handleInvalidCurrentPassword(InvalidCurrentPasswordException exception) {
        return problem(
            HttpStatus.BAD_REQUEST,
            "Invalid current password",
            "The current password is incorrect."
        );
    }

    @ExceptionHandler(InvalidEmailVerificationTokenException.class)
    public ProblemDetail handleInvalidEmailVerificationToken(InvalidEmailVerificationTokenException exception) {
        return switch (exception.getReason()) {
            case EXPIRED -> problem(
                HttpStatus.BAD_REQUEST,
                "Verification token expired",
                "This verification link has expired. Request a new one."
            );
            case INVALID -> problem(
                HttpStatus.BAD_REQUEST,
                "Invalid verification token",
                "This verification link is invalid or has been replaced by a newer one."
            );
        };
    }

    @ExceptionHandler(EmailAlreadyVerifiedException.class)
    public ProblemDetail handleEmailAlreadyVerified(EmailAlreadyVerifiedException exception) {
        return problem(
            HttpStatus.CONFLICT,
            "Email already verified",
            "The email address of this account is already verified."
        );
    }

    @ExceptionHandler(EmailVerificationResendTooSoonException.class)
    public ResponseEntity<ProblemDetail> handleEmailVerificationResendTooSoon(
        EmailVerificationResendTooSoonException exception
    ) {
        return tooManyRequests(
            "Too many requests",
            "A verification email was sent recently. Retry in %d seconds.",
            exception.getRetryAfter()
        );
    }

    @ExceptionHandler(EmailChangeRequestTooSoonException.class)
    public ResponseEntity<ProblemDetail> handleEmailChangeRequestTooSoon(
        EmailChangeRequestTooSoonException exception
    ) {
        return tooManyRequests(
            "Too many requests",
            "An email change was requested recently. Retry in %d seconds.",
            exception.getRetryAfter()
        );
    }

    /**
     * Login locked for this email or IP address. The detail is the same
     * whether an account exists for the email or not.
     */
    @ExceptionHandler(TooManyLoginAttemptsException.class)
    public ResponseEntity<ProblemDetail> handleTooManyLoginAttempts(TooManyLoginAttemptsException exception) {
        return tooManyRequests(
            "Too many login attempts",
            "Too many failed login attempts. Retry in %d seconds.",
            exception.getRetryAfter()
        );
    }

    /** 429 with the delay in the {@code Retry-After} header and in {@code retryAfterSeconds}. */
    private static ResponseEntity<ProblemDetail> tooManyRequests(String title, String detailFormat, Duration retryAfter) {
        long retryAfterSeconds = retryAfter.toSeconds();
        ProblemDetail problem = problem(
            HttpStatus.TOO_MANY_REQUESTS,
            title,
            detailFormat.formatted(retryAfterSeconds)
        );
        problem.setProperty("retryAfterSeconds", retryAfterSeconds);

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
            .header(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds))
            .body(problem);
    }

    @ExceptionHandler(InvalidPasswordResetTokenException.class)
    public ProblemDetail handleInvalidPasswordResetToken(InvalidPasswordResetTokenException exception) {
        return switch (exception.getReason()) {
            case EXPIRED -> problem(
                HttpStatus.BAD_REQUEST,
                "Password reset token expired",
                "This password reset link has expired. Request a new one."
            );
            case INVALID -> problem(
                HttpStatus.BAD_REQUEST,
                "Invalid password reset token",
                "This password reset link is invalid, already used or replaced by a newer one."
            );
        };
    }

    @ExceptionHandler(InvalidEmailChangeTokenException.class)
    public ProblemDetail handleInvalidEmailChangeToken(InvalidEmailChangeTokenException exception) {
        return switch (exception.getReason()) {
            case EXPIRED -> problem(
                HttpStatus.BAD_REQUEST,
                "Email change token expired",
                "This confirmation link has expired. Request the change again."
            );
            case INVALID -> problem(
                HttpStatus.BAD_REQUEST,
                "Invalid email change token",
                "This confirmation link is invalid, already used or replaced by a newer one."
            );
        };
    }

    @ExceptionHandler(EmailUnchangedException.class)
    public ProblemDetail handleEmailUnchanged(EmailUnchangedException exception) {
        return problem(
            HttpStatus.BAD_REQUEST,
            "Email unchanged",
            "The new email address is already the address of this account."
        );
    }

    /**
     * Logged-in user whose email is not verified yet. 403: authenticated,
     * but not allowed until they use the link received by email.
     */
    @ExceptionHandler(EmailNotVerifiedException.class)
    public ProblemDetail handleEmailNotVerified(EmailNotVerifiedException exception) {
        return problem(
            HttpStatus.FORBIDDEN,
            "Email not verified",
            "Verify your email address to perform this action."
        );
    }

    @ExceptionHandler(InvalidUnsubscribeTokenException.class)
    public ProblemDetail handleInvalidUnsubscribeToken(InvalidUnsubscribeTokenException exception) {
        return problem(
            HttpStatus.BAD_REQUEST,
            "Invalid unsubscribe link",
            "This unsubscribe link is invalid. Manage your email preferences from your account."
        );
    }

    @ExceptionHandler(OrganizationNotFoundException.class)
    public ProblemDetail handleOrganizationNotFound(OrganizationNotFoundException exception) {
        return problem(
            HttpStatus.NOT_FOUND,
            "Organization not found",
            "No organization exists with this identifier."
        );
    }

    /**
     * Active member whose role does not allow the action. Mapped to 403:
     * the user already knows the organization exists (non-members get 404).
     */
    @ExceptionHandler(OrganizationAccessDeniedException.class)
    public ProblemDetail handleOrganizationAccessDenied(OrganizationAccessDeniedException exception) {
        return problem(
            HttpStatus.FORBIDDEN,
            "Organization access denied",
            "Your role in this organization does not allow this action."
        );
    }

    @ExceptionHandler(OrganizationSuspendedException.class)
    public ProblemDetail handleOrganizationSuspended(OrganizationSuspendedException exception) {
        return problem(
            HttpStatus.FORBIDDEN,
            "Organization suspended",
            "This organization has been suspended by the platform and cannot be modified. Contact support."
        );
    }

    @ExceptionHandler(PlatformAccessDeniedException.class)
    public ProblemDetail handlePlatformAccessDenied(PlatformAccessDeniedException exception) {
        return problem(
            HttpStatus.FORBIDDEN,
            "Platform access denied",
            "This action is reserved to platform administrators."
        );
    }

    @ExceptionHandler(OnboardingEmailNotFoundException.class)
    public ProblemDetail handleOnboardingEmailNotFound(OnboardingEmailNotFoundException exception) {
        return problem(
            HttpStatus.NOT_FOUND,
            "Onboarding email not found",
            "No onboarding email exists with this identifier."
        );
    }

    @ExceptionHandler(OnboardingEmailArchivedException.class)
    public ProblemDetail handleOnboardingEmailArchived(OnboardingEmailArchivedException exception) {
        return problem(
            HttpStatus.CONFLICT,
            "Onboarding email archived",
            "This onboarding email is archived and can no longer be changed. Create a new one."
        );
    }

    /**
     * Rule broken by the content of an onboarding email (unknown variable,
     * body left empty by the cleaning...). The message is written for the
     * administrator and holds nothing sensitive.
     */
    @ExceptionHandler(InvalidOnboardingEmailException.class)
    public ProblemDetail handleInvalidOnboardingEmail(InvalidOnboardingEmailException exception) {
        return problem(
            HttpStatus.BAD_REQUEST,
            "Invalid onboarding email",
            exception.getMessage()
        );
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ProblemDetail handleUserNotFound(UserNotFoundException exception) {
        return problem(
            HttpStatus.NOT_FOUND,
            "User not found",
            "No user exists with this identifier."
        );
    }

    @ExceptionHandler(PlatformAdminRuleViolationException.class)
    public ProblemDetail handlePlatformAdminRuleViolation(PlatformAdminRuleViolationException exception) {
        String title = switch (exception.getReason()) {
            case SELF_ACTION -> "Cannot act on yourself";
            case LAST_ACTIVE_ADMIN -> "Last active administrator";
            case ACCOUNT_NOT_ACTIVE -> "Account not active";
        };
        return problem(HttpStatus.CONFLICT, title, exception.getMessage());
    }

    @ExceptionHandler(OrganizationMemberNotFoundException.class)
    public ProblemDetail handleOrganizationMemberNotFound(OrganizationMemberNotFoundException exception) {
        return problem(
            HttpStatus.NOT_FOUND,
            "Member not found",
            "This user is not a member of the organization."
        );
    }

    @ExceptionHandler(LastOrganizationAdministratorException.class)
    public ProblemDetail handleLastOrganizationAdministrator(LastOrganizationAdministratorException exception) {
        return problem(
            HttpStatus.CONFLICT,
            "Last administrator",
            "The organization must keep at least one active administrator. Make another member ADMIN first."
        );
    }

    @ExceptionHandler(CannotSuspendYourselfException.class)
    public ProblemDetail handleCannotSuspendYourself(CannotSuspendYourselfException exception) {
        return problem(
            HttpStatus.CONFLICT,
            "Cannot suspend yourself",
            "You cannot suspend your own membership. Ask another administrator."
        );
    }

    @ExceptionHandler(InvalidOrganizationInvitationException.class)
    public ProblemDetail handleInvalidOrganizationInvitation(InvalidOrganizationInvitationException exception) {
        return switch (exception.getReason()) {
            case EXPIRED -> problem(
                HttpStatus.BAD_REQUEST,
                "Invitation expired",
                "This invitation has expired. Ask an administrator of the organization to invite you again."
            );
            case INVALID -> problem(
                HttpStatus.BAD_REQUEST,
                "Invalid invitation",
                "This invitation link is invalid, has been revoked or replaced by a newer one, or was already used."
            );
        };
    }

    /**
     * Logged in with another account than the invited one. 403: the user is
     * authenticated, but this invitation is not theirs.
     */
    @ExceptionHandler(InvitationEmailMismatchException.class)
    public ProblemDetail handleInvitationEmailMismatch(InvitationEmailMismatchException exception) {
        return problem(
            HttpStatus.FORBIDDEN,
            "Invitation for another email",
            "This invitation was sent to another email address. Log in with the account of that address, or sign up with it."
        );
    }

    @ExceptionHandler(OrganizationInvitationNotFoundException.class)
    public ProblemDetail handleOrganizationInvitationNotFound(OrganizationInvitationNotFoundException exception) {
        return problem(
            HttpStatus.NOT_FOUND,
            "Invitation not found",
            "No invitation exists with this identifier in the organization."
        );
    }

    @ExceptionHandler(OrganizationMembershipAlreadyExistsException.class)
    public ProblemDetail handleMembershipAlreadyExists(OrganizationMembershipAlreadyExistsException exception) {
        return problem(
            HttpStatus.CONFLICT,
            "Membership already exists",
            "This user is already a member of the organization."
        );
    }

    /** Request to a protected resource without being logged in. */
    @ExceptionHandler(InsufficientAuthenticationException.class)
    public ProblemDetail handleAuthenticationRequired(InsufficientAuthenticationException exception) {
        return problem(
            HttpStatus.UNAUTHORIZED,
            "Authentication required",
            "You must be logged in to access this resource."
        );
    }

    /**
     * Failed login (bad credentials, disabled account...).
     * The detail is the same for every cause so the response does not reveal
     * whether the account exists.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthenticationFailure(AuthenticationException exception) {
        return problem(
            HttpStatus.UNAUTHORIZED,
            "Authentication failed",
            "Invalid email or password."
        );
    }

    @ExceptionHandler(CsrfException.class)
    public ProblemDetail handleCsrf(CsrfException exception) {
        return problem(
            HttpStatus.FORBIDDEN,
            "Invalid CSRF token",
            "The CSRF token is missing or invalid. Call GET /api/auth/csrf and send the X-XSRF-TOKEN header."
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException exception) {
        return problem(
            HttpStatus.FORBIDDEN,
            "Access denied",
            "You are not allowed to access this resource."
        );
    }

    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
