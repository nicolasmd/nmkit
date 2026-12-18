package com.aiplatform.middleware.application.service.passwordreset;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.application.port.in.user.passwordreset.request.RequestPasswordResetCommand;
import com.aiplatform.middleware.application.port.in.user.passwordreset.request.RequestPasswordResetUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.PasswordResetTokenRepository;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PasswordResetToken;
import com.aiplatform.middleware.domain.user.User;

/**
 * Sends a password reset link. Every "nothing to do" case (unknown or
 * inactive account, link sent less than {@code minInterval} ago) returns
 * silently, exactly like a success: the caller cannot tell them apart.
 */
public class RequestPasswordResetService implements RequestPasswordResetUseCase {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final SecureTokenGenerator tokenGenerator;
    private final EmailOutbox emailOutbox;
    private final Clock clock;
    private final Duration tokenValidity;
    private final Duration minInterval;

    public RequestPasswordResetService(
        UserRepository userRepository,
        PasswordResetTokenRepository tokenRepository,
        SecureTokenGenerator tokenGenerator,
        EmailOutbox emailOutbox,
        Clock clock,
        Duration tokenValidity,
        Duration minInterval
    ) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.tokenRepository = Objects.requireNonNull(tokenRepository);
        this.tokenGenerator = Objects.requireNonNull(tokenGenerator);
        this.emailOutbox = Objects.requireNonNull(emailOutbox);
        this.clock = Objects.requireNonNull(clock);
        this.tokenValidity = Objects.requireNonNull(tokenValidity);
        this.minInterval = Objects.requireNonNull(minInterval);
    }

    @Override
    public void execute(RequestPasswordResetCommand command) {
        Optional<User> found = parse(command.email())
            .flatMap(userRepository::findByEmail)
            .filter(User::isActive);
        if (found.isEmpty()) {
            return;
        }

        User user = found.get();
        Instant now = clock.instant();

        // Anti-spam, silent: a 429 would reveal that the account exists
        Optional<Instant> lastSent = tokenRepository.findLatestCreatedAtByUserId(user.getId());
        if (lastSent.isPresent() && now.isBefore(lastSent.get().plus(minInterval))) {
            return;
        }

        // Only the latest link works
        tokenRepository.deleteUnusedByUserId(user.getId());

        String rawToken = tokenGenerator.generate();
        tokenRepository.save(PasswordResetToken.issue(user.getId(), rawToken, now, tokenValidity));

        emailOutbox.enqueue(new EmailMessage(
            user.getEmail(),
            EmailTemplate.PASSWORD_RESET,
            Map.of(
                "firstName", user.getFirstName(),
                "token", rawToken
            )
        ));
    }

    private static Optional<Email> parse(String email) {
        try {
            return Optional.of(new Email(email));
        } catch (IllegalArgumentException | NullPointerException exception) {
            return Optional.empty();
        }
    }
}
