package com.aiplatform.middleware.application.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.user.EmailAlreadyVerifiedException;
import com.aiplatform.middleware.application.port.in.user.EmailVerificationResendTooSoonException;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.in.user.resendverification.ResendEmailVerificationCommand;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
class ResendEmailVerificationServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-02T10:00:00Z");
    private static final Duration MIN_INTERVAL = Duration.ofMinutes(1);

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailVerificationTokenRepository tokenRepository;

    @Mock
    private EmailVerificationIssuer issuer;

    private ResendEmailVerificationService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new ResendEmailVerificationService(
            userRepository, tokenRepository, issuer, Clock.fixed(NOW, ZoneOffset.UTC), MIN_INTERVAL
        );
        user = User.create(new Email("john@acme.com"), "John", "Doe", NOW.minus(Duration.ofHours(1)));
    }

    @Test
    void shouldInvalidatePreviousLinksAndIssueNewOne() {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(tokenRepository.findLatestCreatedAtByUserId(user.getId())).thenReturn(Optional.of(NOW.minus(MIN_INTERVAL)));

        service.execute(new ResendEmailVerificationCommand(user.getId()));

        InOrder order = inOrder(tokenRepository, issuer);
        order.verify(tokenRepository).deleteUnusedByUserId(user.getId());
        order.verify(issuer).issue(user, NOW);
    }

    @Test
    void shouldIssueWhenNoTokenWasEverSent() {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(tokenRepository.findLatestCreatedAtByUserId(user.getId())).thenReturn(Optional.empty());

        service.execute(new ResendEmailVerificationCommand(user.getId()));

        verify(issuer).issue(user, NOW);
    }

    @Test
    void shouldRejectResendWithinMinimumIntervalWithRemainingDelay() {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(tokenRepository.findLatestCreatedAtByUserId(user.getId()))
            .thenReturn(Optional.of(NOW.minusSeconds(20).minusMillis(500)));

        assertThatThrownBy(() -> service.execute(new ResendEmailVerificationCommand(user.getId())))
            .isInstanceOfSatisfying(EmailVerificationResendTooSoonException.class,
                // 39.5s left, rounded up
                e -> assertThat(e.getRetryAfter()).isEqualTo(Duration.ofSeconds(40)));

        verify(tokenRepository, never()).deleteUnusedByUserId(any());
        verify(issuer, never()).issue(any(), any());
    }

    @Test
    void shouldRejectWhenEmailAlreadyVerified() {
        user.verifyEmail(NOW.minusSeconds(10));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.execute(new ResendEmailVerificationCommand(user.getId())))
            .isInstanceOf(EmailAlreadyVerifiedException.class);

        verify(issuer, never()).issue(any(), any());
    }

    @Test
    void shouldRejectUnknownUser() {
        UserId unknown = UserId.generate();
        when(userRepository.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new ResendEmailVerificationCommand(unknown)))
            .isInstanceOf(UserNotFoundException.class);
    }
}
