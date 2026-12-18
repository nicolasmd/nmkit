package com.aiplatform.middleware.application.service.passwordreset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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

import com.aiplatform.middleware.application.port.in.user.InvalidPasswordResetTokenException;
import com.aiplatform.middleware.application.port.in.user.InvalidPasswordResetTokenException.Reason;
import com.aiplatform.middleware.application.port.in.user.passwordreset.reset.ResetPasswordCommand;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.PasswordResetTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.service.security.LoginThrottleService;
import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.PasswordResetToken;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.support.TestUsers;
import com.aiplatform.middleware.support.RecordingAuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;

@ExtendWith(MockitoExtension.class)
class ResetPasswordServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final String RAW_TOKEN = "raw-token";
    private static final String NEW_PASSWORD = "NewPassword12345";

    @Mock private PasswordResetTokenRepository tokenRepository;
    @Mock private UserRepository userRepository;
    @Mock private UserCredentialRepository credentialRepository;
    @Mock private PasswordHasher passwordHasher;
    @Mock private EmailVerificationTokenRepository emailVerificationTokenRepository;
    @Mock private LoginThrottleService loginThrottle;
    @Mock private EmailOutbox emailOutbox;

    private ResetPasswordService service;
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final User user = TestUsers.user("jane@acme.com");

    @BeforeEach
    void setUp() {
        service = new ResetPasswordService(
            tokenRepository, userRepository, credentialRepository, passwordHasher,
            emailVerificationTokenRepository, loginThrottle, emailOutbox, Clock.fixed(NOW, ZoneOffset.UTC), auditLog
        );
    }

    private PasswordResetToken givenToken(Instant issuedAt) {
        PasswordResetToken token = PasswordResetToken.issue(user.getId(), RAW_TOKEN, issuedAt, Duration.ofHours(1));
        when(tokenRepository.findByTokenHashForUpdate(SecretTokens.hashOf(RAW_TOKEN))).thenReturn(Optional.of(token));
        return token;
    }

    @Test
    void shouldSetTheNewPasswordAndApplyTheSideEffects() {
        PasswordResetToken token = givenToken(NOW.minusSeconds(60));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(passwordHasher.hash(NEW_PASSWORD)).thenReturn("new-hash");

        service.execute(new ResetPasswordCommand(RAW_TOKEN, NEW_PASSWORD));

        verify(credentialRepository).save(user.getId(), "new-hash");
        assertThat(token.isUsed()).isTrue();
        verify(tokenRepository).save(token);
        verify(tokenRepository).deleteUnusedByUserId(user.getId());

        // Email verified on the way
        assertThat(user.isEmailVerified()).isTrue();
        verify(userRepository).save(user);
        verify(emailVerificationTokenRepository).deleteUnusedByUserId(user.getId());

        verify(loginThrottle).reset("jane@acme.com");

        ArgumentCaptor<EmailMessage> message = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailOutbox).enqueue(message.capture());
        assertThat(message.getValue().template()).isEqualTo(EmailTemplate.PASSWORD_CHANGED);
        assertThat(auditLog.single().action()).isEqualTo(AuditAction.PASSWORD_RESET);
        assertThat(auditLog.single().actorId()).isEmpty();
        assertThat(auditLog.single().targetId()).isEqualTo(user.getId().value().toString());
    }

    @Test
    void shouldNotSaveTheUserWhenTheEmailWasAlreadyVerified() {
        user.verifyEmail(NOW.minusSeconds(3600));
        givenToken(NOW.minusSeconds(60));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(passwordHasher.hash(NEW_PASSWORD)).thenReturn("new-hash");

        service.execute(new ResetPasswordCommand(RAW_TOKEN, NEW_PASSWORD));

        verify(userRepository, never()).save(any());
        verifyNoInteractions(emailVerificationTokenRepository);
    }

    @Test
    void shouldRejectAnUnknownToken() {
        when(tokenRepository.findByTokenHashForUpdate(any())).thenReturn(Optional.empty());

        assertRejected(Reason.INVALID);
    }

    @Test
    void shouldRejectAUsedToken() {
        givenToken(NOW.minusSeconds(60)).markUsed(NOW.minusSeconds(30));

        assertRejected(Reason.INVALID);
        assertThat(auditLog.events()).isEmpty();
    }

    @Test
    void shouldRejectAnExpiredToken() {
        givenToken(NOW.minus(Duration.ofHours(2)));

        assertRejected(Reason.EXPIRED);
    }

    @Test
    void shouldRejectTheTokenOfAnInactiveAccount() {
        givenToken(NOW.minusSeconds(60));
        user.deactivate(NOW);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertRejected(Reason.INVALID);
    }

    @Test
    void shouldRejectATooShortPasswordBeforeAnyLookup() {
        assertThatIllegalArgumentException()
            .isThrownBy(() -> service.execute(new ResetPasswordCommand(RAW_TOKEN, "short")));

        verifyNoInteractions(tokenRepository, credentialRepository);
    }

    @Test
    void shouldNotExposeSecretsInCommandToString() {
        assertThat(new ResetPasswordCommand(RAW_TOKEN, NEW_PASSWORD).toString())
            .doesNotContain(RAW_TOKEN)
            .doesNotContain(NEW_PASSWORD);
    }

    private void assertRejected(Reason reason) {
        assertThatThrownBy(() -> service.execute(new ResetPasswordCommand(RAW_TOKEN, NEW_PASSWORD)))
            .isInstanceOfSatisfying(InvalidPasswordResetTokenException.class,
                exception -> assertThat(exception.getReason()).isEqualTo(reason));

        verify(credentialRepository, never()).save(any(), any());
        verifyNoInteractions(emailOutbox, loginThrottle);
    }
}
