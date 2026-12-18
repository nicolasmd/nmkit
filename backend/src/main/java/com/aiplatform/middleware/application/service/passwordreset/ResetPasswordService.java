package com.aiplatform.middleware.application.service.passwordreset;

import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.user.InvalidPasswordResetTokenException;
import com.aiplatform.middleware.application.port.in.user.InvalidPasswordResetTokenException.Reason;
import com.aiplatform.middleware.application.port.in.user.passwordreset.reset.ResetPasswordCommand;
import com.aiplatform.middleware.application.port.in.user.passwordreset.reset.ResetPasswordUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.PasswordResetTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.security.LoginThrottleService;
import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.PasswordResetToken;
import com.aiplatform.middleware.domain.user.RawPassword;
import com.aiplatform.middleware.domain.user.User;

/**
 * Sets a new password with the token of a reset link.
 * <p>
 * Sessions are not closed here: the password hash changes, so
 * {@code SessionRevalidationFilter} rejects every session opened with the
 * previous one at its next request.
 */
public class ResetPasswordService implements ResetPasswordUseCase {

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final UserCredentialRepository credentialRepository;
    private final PasswordHasher passwordHasher;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final LoginThrottleService loginThrottle;
    private final EmailOutbox emailOutbox;
    private final Clock clock;
    private final AuditLog auditLog;

    public ResetPasswordService(
        PasswordResetTokenRepository tokenRepository,
        UserRepository userRepository,
        UserCredentialRepository credentialRepository,
        PasswordHasher passwordHasher,
        EmailVerificationTokenRepository emailVerificationTokenRepository,
        LoginThrottleService loginThrottle,
        EmailOutbox emailOutbox,
        Clock clock,
        AuditLog auditLog
    ) {
        this.tokenRepository = Objects.requireNonNull(tokenRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.credentialRepository = Objects.requireNonNull(credentialRepository);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.emailVerificationTokenRepository = Objects.requireNonNull(emailVerificationTokenRepository);
        this.loginThrottle = Objects.requireNonNull(loginThrottle);
        this.emailOutbox = Objects.requireNonNull(emailOutbox);
        this.clock = Objects.requireNonNull(clock);
        this.auditLog = Objects.requireNonNull(auditLog);
    }

    @Override
    public void execute(ResetPasswordCommand command) {
        RawPassword newPassword = new RawPassword(command.newPassword());
        Instant now = clock.instant();

        // Locked: a double submit waits, then finds the token used
        PasswordResetToken token = tokenRepository
            .findByTokenHashForUpdate(SecretTokens.hashOf(command.token()))
            .orElseThrow(() -> new InvalidPasswordResetTokenException(Reason.INVALID));

        if (token.isUsed()) {
            throw new InvalidPasswordResetTokenException(Reason.INVALID);
        }
        if (token.isExpired(now)) {
            throw new InvalidPasswordResetTokenException(Reason.EXPIRED);
        }

        User user = userRepository.findById(token.getUserId())
            .filter(User::isActive)
            .orElseThrow(() -> new InvalidPasswordResetTokenException(Reason.INVALID));

        credentialRepository.save(user.getId(), passwordHasher.hash(newPassword.value()));

        token.markUsed(now);
        tokenRepository.save(token);
        tokenRepository.deleteUnusedByUserId(user.getId());

        // No actor: whoever holds the link is not logged in
        auditLog.record(AuditEvent.record(
            now, null, AuditAction.PASSWORD_RESET, AuditTargetType.USER,
            user.getId().value().toString(), Map.of()));

        // The link was received at this address: it is verified
        if (user.verifyEmail(now)) {
            userRepository.save(user);
            emailVerificationTokenRepository.deleteUnusedByUserId(user.getId());
        }

        // The legitimate owner does not have to wait for the end of a login lock
        loginThrottle.reset(user.getEmail().value());

        emailOutbox.enqueue(new EmailMessage(
            user.getEmail(),
            EmailTemplate.PASSWORD_CHANGED,
            Map.of("firstName", user.getFirstName())
        ));
    }
}
