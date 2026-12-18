package com.aiplatform.middleware.infrastructure.adapter.out.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;

/**
 * Loads a user and its password hash for Spring Security authentication.
 * The username is the user's email.
 */
public class UserDetailsServiceAdapter implements UserDetailsService {

    private static final String NOT_FOUND_MESSAGE = "User not found";

    private final UserRepository userRepository;
    private final UserCredentialRepository userCredentialRepository;

    public UserDetailsServiceAdapter(
        UserRepository userRepository,
        UserCredentialRepository userCredentialRepository
    ) {
        this.userRepository = userRepository;
        this.userCredentialRepository = userCredentialRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        Email email = toEmail(username);

        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException(NOT_FOUND_MESSAGE));

        String passwordHash = userCredentialRepository
            .findPasswordHashByUserId(user.getId())
            .orElseThrow(() -> new UsernameNotFoundException(NOT_FOUND_MESSAGE));

        return new AuthenticatedUser(
            user.getId(),
            user.getEmail(),
            passwordHash,
            user.isActive(),
            user.isPlatformAdmin()
        );
    }

    private static Email toEmail(String username) {
        try {
            return new Email(username);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new UsernameNotFoundException(NOT_FOUND_MESSAGE, exception);
        }
    }
}
