package com.aiplatform.middleware.application.service.user;

import java.time.Clock;
import com.aiplatform.middleware.application.port.out.audit.AuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;
import com.aiplatform.middleware.domain.audit.AuditEvent;
import com.aiplatform.middleware.domain.audit.AuditTargetType;
import java.util.Map;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.user.changepassword.ChangePasswordCommand;
import com.aiplatform.middleware.application.port.in.user.changepassword.ChangePasswordUseCase;
import com.aiplatform.middleware.application.port.in.user.InvalidCurrentPasswordException;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.PasswordResetTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.RawPassword;
import com.aiplatform.middleware.domain.user.User;

/**
 * Changes the password of the logged-in user. The other sessions are closed
 * by {@code SessionRevalidationFilter} (the password hash changes); the web
 * adapter renews the current one so that it stays open.
 */
public class ChangePasswordService implements ChangePasswordUseCase {

    private final UserRepository userRepository;
    private final UserCredentialRepository userCredentialRepository;
    private final PasswordHasher passwordHasher;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailOutbox emailOutbox;
    private final Clock clock;
    private final AuditLog auditLog;

    public ChangePasswordService(
        UserRepository userRepository,
        UserCredentialRepository userCredentialRepository,
        PasswordHasher passwordHasher,
        PasswordResetTokenRepository passwordResetTokenRepository,
        EmailOutbox emailOutbox,
        Clock clock,
        AuditLog auditLog
    ) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.userCredentialRepository = Objects.requireNonNull(userCredentialRepository);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.passwordResetTokenRepository = Objects.requireNonNull(passwordResetTokenRepository);
        this.emailOutbox = Objects.requireNonNull(emailOutbox);
        this.clock = Objects.requireNonNull(clock);
        this.auditLog = Objects.requireNonNull(auditLog);
    }

    @Override
    public void execute(ChangePasswordCommand command) {
        RawPassword newPassword = new RawPassword(command.newPassword());

        User user = this.userRepository.findById(command.userId())
            .orElseThrow(() -> new UserNotFoundException(command.userId()));

        String currentHash = this.userCredentialRepository
            .findPasswordHashByUserId(user.getId())
            .orElseThrow(() -> new IllegalStateException(
                "No credentials stored for user " + user.getId().value()
            ));

        if (command.currentPassword() == null
                || !passwordHasher.matches(command.currentPassword(), currentHash)) {
            throw new InvalidCurrentPasswordException(user.getId());
        }

        String newHash = passwordHasher.hash(newPassword.value());
        this.userCredentialRepository.save(user.getId(), newHash);

        // A reset link requested before would let someone override the new password
        this.passwordResetTokenRepository.deleteUnusedByUserId(user.getId());

        this.auditLog.record(AuditEvent.record(
            clock.instant(), user.getId(), AuditAction.PASSWORD_CHANGED, AuditTargetType.USER,
            user.getId().value().toString(), Map.of()));

        this.emailOutbox.enqueue(new EmailMessage(
            user.getEmail(),
            EmailTemplate.PASSWORD_CHANGED,
            Map.of("firstName", user.getFirstName())
        ));
    }
}
