package com.aiplatform.middleware.application.service.user;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

import com.aiplatform.middleware.application.port.in.user.InvalidEmailVerificationTokenException;
import com.aiplatform.middleware.application.port.in.user.InvalidEmailVerificationTokenException.Reason;
import com.aiplatform.middleware.application.port.in.user.verifyemail.VerifyEmailCommand;
import com.aiplatform.middleware.application.port.in.user.verifyemail.VerifyEmailUseCase;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.EmailVerificationToken;
import com.aiplatform.middleware.domain.user.User;

public class VerifyEmailService implements VerifyEmailUseCase {

    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public VerifyEmailService(
        EmailVerificationTokenRepository tokenRepository,
        UserRepository userRepository,
        Clock clock
    ) {
        this.tokenRepository = Objects.requireNonNull(tokenRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    public void execute(VerifyEmailCommand command) {
        Instant now = clock.instant();

        EmailVerificationToken token = tokenRepository
            .findByTokenHash(EmailVerificationToken.hashOf(command.token()))
            .orElseThrow(() -> new InvalidEmailVerificationTokenException(Reason.INVALID));

        User user = userRepository.findById(token.getUserId())
            .orElseThrow(() -> new InvalidEmailVerificationTokenException(Reason.INVALID));

        // Idempotent: second click on the link, or an older link of a verified user
        if (user.isEmailVerified()) {
            return;
        }

        if (token.isUsed()) {
            throw new InvalidEmailVerificationTokenException(Reason.INVALID);
        }
        if (token.isExpired(now)) {
            throw new InvalidEmailVerificationTokenException(Reason.EXPIRED);
        }

        token.markUsed(now);
        tokenRepository.save(token);

        user.verifyEmail(now);
        userRepository.save(user);

        // Other links sent to this user are now pointless
        tokenRepository.deleteUnusedByUserId(user.getId());
    }
}
