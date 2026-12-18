package com.aiplatform.middleware.application.service.user;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.domain.user.EmailVerificationToken;
import com.aiplatform.middleware.domain.user.User;

/**
 * Issues a verification token and queues the email carrying it.
 * Shared by signup and resend; runs inside their transaction, so the token
 * and the email exist only if the use case commits.
 */
public class EmailVerificationIssuer {

    private final EmailVerificationTokenRepository tokenRepository;
    private final SecureTokenGenerator tokenGenerator;
    private final EmailOutbox emailOutbox;
    private final Duration tokenValidity;

    public EmailVerificationIssuer(
        EmailVerificationTokenRepository tokenRepository,
        SecureTokenGenerator tokenGenerator,
        EmailOutbox emailOutbox,
        Duration tokenValidity
    ) {
        this.tokenRepository = Objects.requireNonNull(tokenRepository);
        this.tokenGenerator = Objects.requireNonNull(tokenGenerator);
        this.emailOutbox = Objects.requireNonNull(emailOutbox);
        this.tokenValidity = Objects.requireNonNull(tokenValidity);
    }

    public void issue(User user, Instant now) {
        String rawToken = tokenGenerator.generate();

        // Only the hash is stored; the raw value travels in the email only
        tokenRepository.save(EmailVerificationToken.issue(user.getId(), rawToken, now, tokenValidity));

        emailOutbox.enqueue(new EmailMessage(
            user.getEmail(),
            EmailTemplate.EMAIL_VERIFICATION,
            Map.of(
                "firstName", user.getFirstName(),
                "token", rawToken
            )
        ));
    }
}
