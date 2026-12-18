package com.aiplatform.middleware.application.service.emailchange;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.aiplatform.middleware.application.port.in.user.EmailAlreadyUsedException;
import com.aiplatform.middleware.application.port.in.user.EmailChangeRequestTooSoonException;
import com.aiplatform.middleware.application.port.in.user.EmailUnchangedException;
import com.aiplatform.middleware.application.port.in.user.InvalidCurrentPasswordException;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.in.user.emailchange.request.RequestEmailChangeCommand;
import com.aiplatform.middleware.application.port.in.user.emailchange.request.RequestEmailChangeUseCase;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.EmailChangeRequestRepository;
import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.EmailChangeRequest;
import com.aiplatform.middleware.domain.user.User;

public class RequestEmailChangeService implements RequestEmailChangeUseCase {

    private final UserRepository userRepository;
    private final UserCredentialRepository credentialRepository;
    private final PasswordHasher passwordHasher;
    private final EmailChangeRequestRepository requestRepository;
    private final SecureTokenGenerator tokenGenerator;
    private final EmailOutbox emailOutbox;
    private final Clock clock;
    private final Duration tokenValidity;
    private final Duration minInterval;

    public RequestEmailChangeService(
        UserRepository userRepository,
        UserCredentialRepository credentialRepository,
        PasswordHasher passwordHasher,
        EmailChangeRequestRepository requestRepository,
        SecureTokenGenerator tokenGenerator,
        EmailOutbox emailOutbox,
        Clock clock,
        Duration tokenValidity,
        Duration minInterval
    ) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.credentialRepository = Objects.requireNonNull(credentialRepository);
        this.passwordHasher = Objects.requireNonNull(passwordHasher);
        this.requestRepository = Objects.requireNonNull(requestRepository);
        this.tokenGenerator = Objects.requireNonNull(tokenGenerator);
        this.emailOutbox = Objects.requireNonNull(emailOutbox);
        this.clock = Objects.requireNonNull(clock);
        this.tokenValidity = Objects.requireNonNull(tokenValidity);
        this.minInterval = Objects.requireNonNull(minInterval);
    }

    @Override
    public void execute(RequestEmailChangeCommand command) {
        Email newEmail = new Email(command.newEmail());
        Instant now = clock.instant();

        User user = userRepository.findById(command.userId())
            .orElseThrow(() -> new UserNotFoundException(command.userId()));

        // Checked first: a stolen session alone must not be enough, nor reveal which emails are taken
        String currentHash = credentialRepository.findPasswordHashByUserId(user.getId())
            .orElseThrow(() -> new IllegalStateException(
                "No credentials stored for user " + user.getId().value()
            ));
        if (command.currentPassword() == null
                || !passwordHasher.matches(command.currentPassword(), currentHash)) {
            throw new InvalidCurrentPasswordException(user.getId());
        }

        if (user.getEmail().equals(newEmail)) {
            throw new EmailUnchangedException(user.getId());
        }
        if (userRepository.existsByEmail(newEmail)) {
            throw new EmailAlreadyUsedException(newEmail);
        }

        Optional<Instant> lastSent = requestRepository.findLatestCreatedAtByUserId(user.getId());
        if (lastSent.isPresent()) {
            Instant allowedAt = lastSent.get().plus(minInterval);
            if (now.isBefore(allowedAt)) {
                throw new EmailChangeRequestTooSoonException(roundUpToSeconds(Duration.between(now, allowedAt)));
            }
        }

        // Only the latest request can be confirmed
        requestRepository.deleteUnusedByUserId(user.getId());

        String rawToken = tokenGenerator.generate();
        requestRepository.save(EmailChangeRequest.issue(user.getId(), newEmail, rawToken, now, tokenValidity));

        emailOutbox.enqueue(new EmailMessage(
            newEmail,
            EmailTemplate.EMAIL_CHANGE_CONFIRMATION,
            Map.of(
                "firstName", user.getFirstName(),
                "newEmail", newEmail.value(),
                "token", rawToken
            )
        ));
    }

    private static Duration roundUpToSeconds(Duration duration) {
        long seconds = duration.toSeconds() + (duration.toNanosPart() > 0 ? 1 : 0);
        return Duration.ofSeconds(Math.max(1, seconds));
    }
}
