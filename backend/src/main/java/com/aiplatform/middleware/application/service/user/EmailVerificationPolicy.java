package com.aiplatform.middleware.application.service.user;

import java.util.Objects;

import com.aiplatform.middleware.application.port.in.user.EmailNotVerifiedException;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

/**
 * Users can log in before verifying their email, but some actions require it.
 * Checked in the use cases rather than in Spring Security, so the rule holds
 * whatever the entry point and is read from the database, not the session.
 */
public class EmailVerificationPolicy {

    private final UserRepository userRepository;

    public EmailVerificationPolicy(UserRepository userRepository) {
        this.userRepository = Objects.requireNonNull(userRepository);
    }

    /**
     * @throws EmailNotVerifiedException if the user is unknown or has not verified their email
     */
    public void requireVerified(UserId userId) {
        userRepository.findById(userId)
            .filter(User::isEmailVerified)
            .orElseThrow(() -> new EmailNotVerifiedException(userId));
    }
}
