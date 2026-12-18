package com.aiplatform.middleware.infrastructure.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.time.Duration;
import java.util.UUID;

import com.aiplatform.middleware.application.port.in.admin.PlatformAccessDeniedException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationAccessDeniedException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationMembershipAlreadyExistsException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationSuspendedException;
import com.aiplatform.middleware.application.port.in.user.EmailAlreadyUsedException;
import com.aiplatform.middleware.application.port.in.user.EmailAlreadyVerifiedException;
import com.aiplatform.middleware.application.port.in.user.EmailNotVerifiedException;
import com.aiplatform.middleware.application.port.in.user.EmailVerificationResendTooSoonException;
import com.aiplatform.middleware.application.port.in.user.InvalidEmailVerificationTokenException;
import com.aiplatform.middleware.application.port.in.user.InvalidCurrentPasswordException;
import com.aiplatform.middleware.application.port.in.user.InvalidUnsubscribeTokenException;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;

class RestExceptionHandlerTest {

    private final RestExceptionHandler handler = new RestExceptionHandler();

    @Test
    void shouldMapEmailAlreadyUsedToConflictWithoutLeakingEmail() {
        EmailAlreadyUsedException exception =
            new EmailAlreadyUsedException(new Email("johndoe@acme.com"));

        ProblemDetail problem = handler.handleEmailAlreadyUsed(exception);

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getTitle()).isEqualTo("Email already used");
        assertThat(problem.getDetail()).doesNotContain("johndoe@acme.com");
    }

    @Test
    void shouldMapOrganizationNotFoundToNotFound() {
        UUID id = UUID.randomUUID();

        ProblemDetail problem = handler.handleOrganizationNotFound(
            new OrganizationNotFoundException(OrganizationId.from(id)));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(problem.getTitle()).isEqualTo("Organization not found");
        assertThat(problem.getDetail()).doesNotContain(id.toString());
    }

    @Test
    void shouldMapUserNotFoundToNotFound() {
        UUID id = UUID.randomUUID();

        ProblemDetail problem = handler.handleUserNotFound(
            new UserNotFoundException(UserId.from(id)));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
        assertThat(problem.getTitle()).isEqualTo("User not found");
        assertThat(problem.getDetail()).doesNotContain(id.toString());
    }

    @Test
    void shouldMapMembershipAlreadyExistsToConflict() {
        ProblemDetail problem = handler.handleMembershipAlreadyExists(
            new OrganizationMembershipAlreadyExistsException(
                OrganizationId.from(UUID.randomUUID()),
                UserId.from(UUID.randomUUID())));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getTitle()).isEqualTo("Membership already exists");
    }

    @Test
    void shouldMapInvalidCurrentPasswordToBadRequest() {
        ProblemDetail problem = handler.handleInvalidCurrentPassword(
            new InvalidCurrentPasswordException(UserId.from(UUID.randomUUID())));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getTitle()).isEqualTo("Invalid current password");
    }

    @Test
    void shouldMapOrganizationAccessDeniedToForbiddenWithoutLeakingIds() {
        UUID organizationId = UUID.randomUUID();
        ProblemDetail problem = handler.handleOrganizationAccessDenied(
            new OrganizationAccessDeniedException(
                OrganizationId.from(organizationId),
                UserId.from(UUID.randomUUID())));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(problem.getTitle()).isEqualTo("Organization access denied");
        assertThat(problem.getDetail()).doesNotContain(organizationId.toString());
    }

    @Test
    void shouldMapPlatformAccessDeniedToForbiddenWithoutLeakingIds() {
        UUID userId = UUID.randomUUID();
        ProblemDetail problem = handler.handlePlatformAccessDenied(
            new PlatformAccessDeniedException(UserId.from(userId)));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(problem.getTitle()).isEqualTo("Platform access denied");
        assertThat(problem.getDetail()).doesNotContain(userId.toString());
    }

    @Test
    void shouldMapOrganizationSuspendedToForbiddenWithoutLeakingIds() {
        UUID organizationId = UUID.randomUUID();
        ProblemDetail problem = handler.handleOrganizationSuspended(
            new OrganizationSuspendedException(OrganizationId.from(organizationId)));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(problem.getTitle()).isEqualTo("Organization suspended");
        assertThat(problem.getDetail()).doesNotContain(organizationId.toString());
    }

    @Test
    void shouldMapInvalidVerificationTokenToBadRequest() {
        ProblemDetail problem = handler.handleInvalidEmailVerificationToken(
            new InvalidEmailVerificationTokenException(InvalidEmailVerificationTokenException.Reason.INVALID));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getTitle()).isEqualTo("Invalid verification token");
    }

    @Test
    void shouldMapExpiredVerificationTokenToBadRequestWithDistinctTitle() {
        ProblemDetail problem = handler.handleInvalidEmailVerificationToken(
            new InvalidEmailVerificationTokenException(InvalidEmailVerificationTokenException.Reason.EXPIRED));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getTitle()).isEqualTo("Verification token expired");
    }

    @Test
    void shouldMapEmailAlreadyVerifiedToConflict() {
        ProblemDetail problem = handler.handleEmailAlreadyVerified(
            new EmailAlreadyVerifiedException(UserId.generate()));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(problem.getTitle()).isEqualTo("Email already verified");
    }

    @Test
    void shouldMapResendTooSoonToTooManyRequestsWithRetryAfter() {
        ResponseEntity<ProblemDetail> response = handler.handleEmailVerificationResendTooSoon(
            new EmailVerificationResendTooSoonException(Duration.ofSeconds(42)));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(response.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("42");
        assertThat(response.getBody().getTitle()).isEqualTo("Too many requests");
        assertThat(response.getBody().getProperties()).containsEntry("retryAfterSeconds", 42L);
    }

    @Test
    void shouldMapEmailNotVerifiedToForbiddenWithoutLeakingIds() {
        UUID userId = UUID.randomUUID();
        ProblemDetail problem = handler.handleEmailNotVerified(
            new EmailNotVerifiedException(UserId.from(userId)));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(problem.getTitle()).isEqualTo("Email not verified");
        assertThat(problem.getDetail()).doesNotContain(userId.toString());
    }

    @Test
    void shouldMapInvalidUnsubscribeTokenToBadRequest() {
        ProblemDetail problem = handler.handleInvalidUnsubscribeToken(new InvalidUnsubscribeTokenException());

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
        assertThat(problem.getTitle()).isEqualTo("Invalid unsubscribe link");
    }
}
