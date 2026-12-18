package com.aiplatform.middleware.infrastructure.adapter.out.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.aiplatform.middleware.application.port.out.user.PasswordHasher;

/**
 * Argon2id implementation of {@link PasswordHasher}.
 * Produces a self-describing PHC string: {@code $argon2id$v=19$m=19456,t=2,p=1$<salt>$<hash>}.
 * Parameters follow the OWASP Password Storage Cheat Sheet recommendation.
 */
@Configuration 
public class Argon2PasswordHasherAdapter implements PasswordHasher {

    private static final int SALT_LENGTH_BYTES = 16;
    private static final int HASH_LENGTH_BYTES = 32;
    private static final int PARALLELISM = 1;
    private static final int MEMORY_KIB = 19_456;
    private static final int ITERATIONS = 2;

    private final Argon2PasswordEncoder encoder;

    public Argon2PasswordHasherAdapter() {
        this.encoder = new Argon2PasswordEncoder(
            SALT_LENGTH_BYTES,
            HASH_LENGTH_BYTES,
            PARALLELISM,
            MEMORY_KIB,
            ITERATIONS
        );
    }

    @Override
    public String hash(String rawPassword) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Password must not be empty");
        }
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String hash) {
        if (rawPassword == null || rawPassword.isEmpty()) {
            throw new IllegalArgumentException("Password must not be empty");
        }

        if (hash == null || hash.isEmpty()) {
            throw new IllegalArgumentException("Hash must not be empty");
        }

        return encoder.matches(rawPassword, hash);
    }

    @Bean
    public PasswordEncoder passwordEncoder(PasswordHasher passwordHasher) {
        return new PasswordEncoder() {

            @Override
            public String encode(CharSequence rawPassword) {
                return passwordHasher.hash(rawPassword.toString());
            }

            @Override
            public boolean matches(
                CharSequence rawPassword,
                String encodedPassword
            ) {
                return passwordHasher.matches(
                    rawPassword.toString(),
                    encodedPassword
                );
            }
        };
    }
}
