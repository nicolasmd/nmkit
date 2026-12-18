package com.aiplatform.middleware.application.service.user;

import java.time.Clock;
import java.time.Instant;

import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserResult;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.in.user.EmailAlreadyUsedException;
import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.RawPassword;
import com.aiplatform.middleware.domain.user.User;

public class CreateUserService implements CreateUserUseCase {

    private final UserRepository userRepository;
    private final UserCredentialRepository userCredentialRepository;
    private final PasswordHasher passwordHasher;
    private final EmailVerificationIssuer emailVerificationIssuer;
    private final Clock clock;

    public CreateUserService(
        UserRepository userRepository,
        UserCredentialRepository userCredentialRepository,
        PasswordHasher passwordHasher,
        EmailVerificationIssuer emailVerificationIssuer,
        Clock clock
    ) {
        this.userRepository = userRepository;
        this.userCredentialRepository = userCredentialRepository;
        this.passwordHasher = passwordHasher;
        this.emailVerificationIssuer = emailVerificationIssuer;
        this.clock = clock;
    }

    @Override
    public CreateUserResult execute(CreateUserCommand command) {
        RawPassword password = new RawPassword(command.password());

        Email email = new Email(command.email());

        if (this.userRepository.existsByEmail(email)) {
            throw new EmailAlreadyUsedException(email);
        }

        Instant now = this.clock.instant();

        User user = User.create(
            email,
            command.firstName(),
            command.lastName(),
            now
        );

        String hashedPassword = passwordHasher.hash(password.value());

        this.userRepository.save(user);
        this.userCredentialRepository.save(user.getId(), hashedPassword);

        // Same transaction: no account without its verification email, and vice versa
        this.emailVerificationIssuer.issue(user, now);

        return CreateUserResult.from(user);
    }
}