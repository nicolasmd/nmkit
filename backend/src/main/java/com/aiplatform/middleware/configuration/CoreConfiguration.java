package com.aiplatform.middleware.configuration;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.userdetails.UserDetailsService;

import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.security.Argon2PasswordHasherAdapter;
import com.aiplatform.middleware.infrastructure.adapter.out.security.SecureRandomTokenGenerator;
import com.aiplatform.middleware.infrastructure.adapter.out.security.UserDetailsServiceAdapter;

/**
 * Technical adapters shared by every domain: clock, password hashing,
 * random tokens, and the user lookup used by Spring Security.
 */
@Configuration
public class CoreConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public PasswordHasher passwordHasher() {
        return new Argon2PasswordHasherAdapter();
    }

    @Bean
    public SecureTokenGenerator secureTokenGenerator() {
        return new SecureRandomTokenGenerator();
    }

    @Bean
    public UserDetailsService userDetailsService(
        UserRepository userRepository,
        UserCredentialRepository userCredentialRepository
    ) {
        return new UserDetailsServiceAdapter(
            userRepository,
            userCredentialRepository
        );
    }
}
