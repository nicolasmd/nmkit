package com.aiplatform.middleware.application.service.emailchange;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.user.EmailAlreadyUsedException;
import com.aiplatform.middleware.application.port.in.user.InvalidEmailChangeTokenException;
import com.aiplatform.middleware.application.port.in.user.InvalidEmailChangeTokenException.Reason;
import com.aiplatform.middleware.application.port.in.user.emailchange.confirm.ConfirmEmailChangeCommand;
import com.aiplatform.middleware.application.port.in.user.emailchange.confirm.ConfirmEmailChangeUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.EmailChangeRequestRepository;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.PasswordResetTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.EmailChangeRequest;
import com.aiplatform.middleware.domain.user.User;

/**
 * Applies an email change with the token of the confirmation link.
 * <p>
 * Sessions are not closed here: the email is the login name, so
 * {@code SessionRevalidationFilter} no longer finds the account under the
 * previous address and rejects every session at its next request.
 */
public class ConfirmEmailChangeService implements ConfirmEmailChangeUseCase {

    private final EmailChangeRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailOutbox emailOutbox;
    private final Clock clock;
    private final AuditLog auditLog;

    public ConfirmEmailChangeService(
        EmailChangeRequestRepository requestRepository,
        UserRepository userRepository,
        EmailVerificationTokenRepository emailVerificationTokenRepository,
        PasswordResetTokenRepository passwordResetTokenRepository,
        EmailOutbox emailOutbox,
        Clock clock,
        AuditLog auditLog
    ) {
        this.requestRepository = Objects.requireNonNull(requestRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.emailVerificationTokenRepository = Objects.requireNonNull(emailVerificationTokenRepository);
        this.passwordResetTokenRepository = Objects.requireNonNull(passwordResetTokenRepository);
        this.emailOutbox = Objects.requireNonNull(emailOutbox);
        this.clock = Objects.requireNonNull(clock);
        this.auditLog = Objects.requireNonNull(auditLog);
    }

    @Override
    public void execute(ConfirmEmailChangeCommand command) {
        Instant now = clock.instant();

        // Locked: a double submit waits, then finds the request used
        EmailChangeRequest request = requestRepository
            .findByTokenHashForUpdate(SecretTokens.hashOf(command.token()))
            .orElseThrow(() -> new InvalidEmailChangeTokenException(Reason.INVALID));

        if (request.isUsed()) {
            throw new InvalidEmailChangeTokenException(Reason.INVALID);
        }
        if (request.isExpired(now)) {
            throw new InvalidEmailChangeTokenException(Reason.EXPIRED);
        }

        User user = userRepository.findById(request.getUserId())
            .filter(User::isActive)
            .orElseThrow(() -> new InvalidEmailChangeTokenException(Reason.INVALID));

        Email newEmail = request.getNewEmail();

        // Another account may have taken the address since the request
        // (the unique constraint on users.email remains the last guard)
        boolean takenByOther = userRepository.findByEmail(newEmail)
            .filter(other -> !other.getId().equals(user.getId()))
            .isPresent();
        if (takenByOther) {
            throw new EmailAlreadyUsedException(newEmail);
        }

        Email previousEmail = user.getEmail();
        if (user.changeEmail(newEmail, now)) {
            userRepository.save(user);
            // No actor: the link may be opened without a session; the target is the account
            auditLog.record(AuditEvent.record(
                now, null, AuditAction.EMAIL_CHANGED, AuditTargetType.USER,
                user.getId().value().toString(),
                Map.of("previousEmail", previousEmail.value(), "newEmail", newEmail.value())));
        }

        request.markUsed(now);
        requestRepository.save(request);

        // Links sent before the change are pointless, or point to the previous address
        requestRepository.deleteUnusedByUserId(user.getId());
        emailVerificationTokenRepository.deleteUnusedByUserId(user.getId());
        passwordResetTokenRepository.deleteUnusedByUserId(user.getId());

        emailOutbox.enqueue(new EmailMessage(
            previousEmail,
            EmailTemplate.EMAIL_CHANGED,
            Map.of(
                "firstName", user.getFirstName(),
                "maskedNewEmail", mask(newEmail)
            )
        ));
    }

    /** {@code jane.doe@acme.com} becomes {@code j***@acme.com}. */
    static String mask(Email email) {
        String value = email.value();
        int at = value.indexOf('@');
        return value.charAt(0) + "***" + value.substring(at);
    }
}
