package com.aiplatform.middleware.application.service.user;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.user.EmailNotVerifiedException;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
class EmailVerificationPolicyTest {

    private static final Instant NOW = Instant.parse("2026-01-02T10:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Test
    void shouldAcceptVerifiedUser() {
        User user = User.create(new Email("john@acme.com"), "John", "Doe", NOW);
        user.verifyEmail(NOW);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatCode(() -> new EmailVerificationPolicy(userRepository).requireVerified(user.getId()))
            .doesNotThrowAnyException();
    }

    @Test
    void shouldRejectUnverifiedUser() {
        User user = User.create(new Email("john@acme.com"), "John", "Doe", NOW);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> new EmailVerificationPolicy(userRepository).requireVerified(user.getId()))
            .isInstanceOf(EmailNotVerifiedException.class);
    }

    @Test
    void shouldRejectUnknownUser() {
        UserId unknown = UserId.generate();
        when(userRepository.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new EmailVerificationPolicy(userRepository).requireVerified(unknown))
            .isInstanceOf(EmailNotVerifiedException.class);
    }
}
