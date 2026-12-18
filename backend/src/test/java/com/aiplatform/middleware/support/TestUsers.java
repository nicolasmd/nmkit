package com.aiplatform.middleware.support;

import java.time.Instant;

import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

/** Shortcuts for tests that need users in a given state. */
public final class TestUsers {

    private TestUsers() {
    }

    /** A new in-memory user "Jane Doe" with this email (not saved). */
    public static User user(String email) {
        return User.create(new Email(email), "Jane", "Doe", Instant.parse("2026-01-01T10:00:00Z"));
    }

    /**
     * Marks a freshly registered user as having verified their email, as if
     * they had clicked the link: required to create organizations or add members.
     */
    public static void markEmailVerified(UserRepository userRepository, UserId userId) {
        User user = userRepository.findById(userId).orElseThrow();
        user.verifyEmail(Instant.now());
        userRepository.save(user);
    }
}
