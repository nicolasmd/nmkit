package com.aiplatform.middleware.application.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.user.InvalidEmailVerificationTokenException;
import com.aiplatform.middleware.application.port.in.user.InvalidEmailVerificationTokenException.Reason;
import com.aiplatform.middleware.application.port.in.user.verifyemail.VerifyEmailCommand;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.EmailVerificationToken;
import com.aiplatform.middleware.domain.user.User;

@ExtendWith(MockitoExtension.class)
class VerifyEmailServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-02T10:00:00Z");
    private static final String RAW_TOKEN = "raw-token";

    @Mock
    private EmailVerificationTokenRepository tokenRepository;

    @Mock
    private UserRepository userRepository;

    private VerifyEmailService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new VerifyEmailService(tokenRepository, userRepository, Clock.fixed(NOW, ZoneOffset.UTC));
        user = User.create(new Email("john@acme.com"), "John", "Doe", NOW.minus(Duration.ofHours(1)));
    }

    @Test
    void shouldVerifyEmailAndConsumeToken() {
        EmailVerificationToken token = givenToken(NOW.minus(Duration.ofHours(1)));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        service.execute(new VerifyEmailCommand(RAW_TOKEN));

        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertThat(savedUser.getValue().isEmailVerified()).isTrue();
        assertThat(savedUser.getValue().getEmailVerifiedAt()).contains(NOW);

        verify(tokenRepository).save(token);
        assertThat(token.getUsedAt()).contains(NOW);
        verify(tokenRepository).deleteUnusedByUserId(user.getId());
    }

    @Test
    void shouldLookUpTokenByHashNotRawValue() {
        when(tokenRepository.findByTokenHash(EmailVerificationToken.hashOf(RAW_TOKEN))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new VerifyEmailCommand(RAW_TOKEN)))
            .isInstanceOf(InvalidEmailVerificationTokenException.class);

        verify(tokenRepository, never()).findByTokenHash(RAW_TOKEN);
    }

    @Test
    void shouldRejectUnknownToken() {
        when(tokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new VerifyEmailCommand("unknown")))
            .isInstanceOfSatisfying(InvalidEmailVerificationTokenException.class,
                e -> assertThat(e.getReason()).isEqualTo(Reason.INVALID));

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectExpiredToken() {
        givenToken(NOW.minus(Duration.ofHours(25)));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.execute(new VerifyEmailCommand(RAW_TOKEN)))
            .isInstanceOfSatisfying(InvalidEmailVerificationTokenException.class,
                e -> assertThat(e.getReason()).isEqualTo(Reason.EXPIRED));

        verify(userRepository, never()).save(any());
        verify(tokenRepository, never()).save(any());
    }

    @Test
    void shouldAcceptAnyTokenOfAlreadyVerifiedUserWithoutChanges() {
        // Second click on the link: the token is used and the user verified
        EmailVerificationToken token = givenToken(NOW.minus(Duration.ofHours(25)));
        token.markUsed(NOW.minus(Duration.ofHours(24).plusMinutes(30)));
        user.verifyEmail(NOW.minus(Duration.ofHours(24).plusMinutes(30)));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        service.execute(new VerifyEmailCommand(RAW_TOKEN));

        verify(userRepository, never()).save(any());
        verify(tokenRepository, never()).save(any());
        verify(tokenRepository, never()).deleteUnusedByUserId(any());
    }

    @Test
    void shouldRejectUsedTokenOfUnverifiedUser() {
        EmailVerificationToken token = givenToken(NOW.minus(Duration.ofHours(1)));
        token.markUsed(NOW.minusSeconds(60));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.execute(new VerifyEmailCommand(RAW_TOKEN)))
            .isInstanceOfSatisfying(InvalidEmailVerificationTokenException.class,
                e -> assertThat(e.getReason()).isEqualTo(Reason.INVALID));
    }

    @Test
    void shouldRejectTokenOfDeletedUser() {
        givenToken(NOW.minus(Duration.ofHours(1)));
        when(userRepository.findById(user.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new VerifyEmailCommand(RAW_TOKEN)))
            .isInstanceOf(InvalidEmailVerificationTokenException.class);
    }

    private EmailVerificationToken givenToken(Instant issuedAt) {
        EmailVerificationToken token = EmailVerificationToken.issue(user.getId(), RAW_TOKEN, issuedAt, Duration.ofHours(24));
        when(tokenRepository.findByTokenHash(EmailVerificationToken.hashOf(RAW_TOKEN))).thenReturn(Optional.of(token));
        return token;
    }
}
