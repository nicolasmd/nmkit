package com.aiplatform.middleware.application.service.user;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.application.port.in.user.EmailAlreadyVerifiedException;
import com.aiplatform.middleware.application.port.in.user.EmailVerificationResendTooSoonException;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.in.user.resendverification.ResendEmailVerificationCommand;
import com.aiplatform.middleware.application.port.in.user.resendverification.ResendEmailVerificationUseCase;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.User;

public class ResendEmailVerificationService implements ResendEmailVerificationUseCase {

    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository tokenRepository;
    private final EmailVerificationIssuer issuer;
    private final Clock clock;
    private final Duration minInterval;

    public ResendEmailVerificationService(
        UserRepository userRepository,
        EmailVerificationTokenRepository tokenRepository,
        EmailVerificationIssuer issuer,
        Clock clock,
        Duration minInterval
    ) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.tokenRepository = Objects.requireNonNull(tokenRepository);
        this.issuer = Objects.requireNonNull(issuer);
        this.clock = Objects.requireNonNull(clock);
        this.minInterval = Objects.requireNonNull(minInterval);
    }

    @Override
    public void execute(ResendEmailVerificationCommand command) {
        Instant now = clock.instant();

        User user = userRepository.findById(command.userId())
            .orElseThrow(() -> new UserNotFoundException(command.userId()));

        if (user.isEmailVerified()) {
            throw new EmailAlreadyVerifiedException(user.getId());
        }

        // Simple anti-spam: at most one email per interval, based on the last token issued
        Optional<Instant> lastSent = tokenRepository.findLatestCreatedAtByUserId(user.getId());
        if (lastSent.isPresent()) {
            Instant allowedAt = lastSent.get().plus(minInterval);
            if (now.isBefore(allowedAt)) {
                throw new EmailVerificationResendTooSoonException(roundUpToSeconds(Duration.between(now, allowedAt)));
            }
        }

        // Links sent before stop working: only the latest email is valid
        tokenRepository.deleteUnusedByUserId(user.getId());
        issuer.issue(user, now);
    }

    private static Duration roundUpToSeconds(Duration duration) {
        long seconds = duration.toSeconds() + (duration.toNanosPart() > 0 ? 1 : 0);
        return Duration.ofSeconds(Math.max(1, seconds));
    }
}
