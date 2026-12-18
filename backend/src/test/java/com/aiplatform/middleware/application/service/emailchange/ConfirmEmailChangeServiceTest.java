package com.aiplatform.middleware.application.service.emailchange;

import static org.assertj.core.api.Assertions.assertThat;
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

import com.aiplatform.middleware.application.port.in.user.EmailAlreadyUsedException;
import com.aiplatform.middleware.application.port.in.user.InvalidEmailChangeTokenException;
import com.aiplatform.middleware.application.port.in.user.InvalidEmailChangeTokenException.Reason;
import com.aiplatform.middleware.application.port.in.user.emailchange.confirm.ConfirmEmailChangeCommand;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.EmailChangeRequestRepository;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.PasswordResetTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.EmailChangeRequest;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.support.TestUsers;
import com.aiplatform.middleware.support.RecordingAuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;

@ExtendWith(MockitoExtension.class)
class ConfirmEmailChangeServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final String RAW_TOKEN = "raw-token";
    private static final Email NEW_EMAIL = new Email("jane.doe@new.com");

    @Mock private EmailChangeRequestRepository requestRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmailVerificationTokenRepository emailVerificationTokenRepository;
    @Mock private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock private EmailOutbox emailOutbox;

    private ConfirmEmailChangeService service;
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private final User user = TestUsers.user("jane@old.com");

    @BeforeEach
    void setUp() {
        service = new ConfirmEmailChangeService(
            requestRepository, userRepository, emailVerificationTokenRepository,
            passwordResetTokenRepository, emailOutbox, Clock.fixed(NOW, ZoneOffset.UTC), auditLog
        );
    }

    private EmailChangeRequest givenRequest(Instant issuedAt) {
        EmailChangeRequest request = EmailChangeRequest.issue(
            user.getId(), NEW_EMAIL, RAW_TOKEN, issuedAt, Duration.ofHours(24));
        when(requestRepository.findByTokenHashForUpdate(SecretTokens.hashOf(RAW_TOKEN)))
            .thenReturn(Optional.of(request));
        return request;
    }

    @Test
    void shouldChangeTheAddressAndNotifyThePreviousOne() {
        EmailChangeRequest request = givenRequest(NOW.minusSeconds(60));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(userRepository.findByEmail(NEW_EMAIL)).thenReturn(Optional.empty());

        service.execute(new ConfirmEmailChangeCommand(RAW_TOKEN));

        assertThat(user.getEmail()).isEqualTo(NEW_EMAIL);
        assertThat(user.isEmailVerified()).isTrue();
        verify(userRepository).save(user);
        assertThat(request.isUsed()).isTrue();
        verify(requestRepository).save(request);
        verify(requestRepository).deleteUnusedByUserId(user.getId());
        verify(emailVerificationTokenRepository).deleteUnusedByUserId(user.getId());
        verify(passwordResetTokenRepository).deleteUnusedByUserId(user.getId());

        ArgumentCaptor<EmailMessage> message = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailOutbox).enqueue(message.capture());
        assertThat(message.getValue().to()).isEqualTo(new Email("jane@old.com"));
        assertThat(message.getValue().template()).isEqualTo(EmailTemplate.EMAIL_CHANGED);
        assertThat(message.getValue().params()).containsEntry("maskedNewEmail", "j***@new.com");
        assertThat(auditLog.single().action()).isEqualTo(AuditAction.EMAIL_CHANGED);
        assertThat(auditLog.single().details()).containsEntry("previousEmail", "jane@old.com");
    }

    @Test
    void shouldRejectAnAddressTakenByAnotherAccountInTheMeantime() {
        givenRequest(NOW.minusSeconds(60));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(userRepository.findByEmail(NEW_EMAIL)).thenReturn(Optional.of(TestUsers.user(NEW_EMAIL.value())));

        assertThatThrownBy(() -> service.execute(new ConfirmEmailChangeCommand(RAW_TOKEN)))
            .isInstanceOf(EmailAlreadyUsedException.class);

        verify(userRepository, never()).save(any());
        verifyNoInteractions(emailOutbox);
        assertThat(auditLog.events()).isEmpty();
    }

    @Test
    void shouldRejectAnUnknownToken() {
        when(requestRepository.findByTokenHashForUpdate(any())).thenReturn(Optional.empty());

        assertRejected(Reason.INVALID);
    }

    @Test
    void shouldRejectAUsedToken() {
        givenRequest(NOW.minusSeconds(60)).markUsed(NOW.minusSeconds(30));

        assertRejected(Reason.INVALID);
    }

    @Test
    void shouldRejectAnExpiredToken() {
        givenRequest(NOW.minus(Duration.ofHours(25)));

        assertRejected(Reason.EXPIRED);
    }

    @Test
    void shouldRejectTheTokenOfAnInactiveAccount() {
        givenRequest(NOW.minusSeconds(60));
        user.deactivate(NOW);
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        assertRejected(Reason.INVALID);
    }

    @Test
    void shouldMaskTheLocalPartOfTheAddress() {
        assertThat(ConfirmEmailChangeService.mask(new Email("a@b.io"))).isEqualTo("a***@b.io");
    }

    private void assertRejected(Reason reason) {
        assertThatThrownBy(() -> service.execute(new ConfirmEmailChangeCommand(RAW_TOKEN)))
            .isInstanceOfSatisfying(InvalidEmailChangeTokenException.class,
                exception -> assertThat(exception.getReason()).isEqualTo(reason));

        verify(userRepository, never()).save(any());
        verifyNoInteractions(emailOutbox);
    }
}
