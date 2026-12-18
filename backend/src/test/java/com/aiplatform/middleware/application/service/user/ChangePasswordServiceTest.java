package com.aiplatform.middleware.application.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.user.changepassword.ChangePasswordCommand;
import com.aiplatform.middleware.application.port.in.user.InvalidCurrentPasswordException;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.PasswordResetTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.support.RecordingAuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;

@ExtendWith(MockitoExtension.class)
class ChangePasswordServiceTest {

    private static final String CURRENT_PASSWORD = "CurrentPassword123";
    private static final String CURRENT_HASH = "current-hash";
    private static final String NEW_PASSWORD = "NewPassword12345";
    private static final String NEW_HASH = "new-hash";
    private static final Instant NOW = Instant.parse("2026-02-01T10:00:00Z");

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserCredentialRepository userCredentialRepository;

    @Mock
    private PasswordHasher passwordHasher;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private EmailOutbox emailOutbox;

    private ChangePasswordService service;
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private User user;
    private UserId userId;

    @BeforeEach
    void setup() {
        this.user = User.create(
            new Email("john.doe@acme.com"),
            "John",
            "Doe",
            Instant.parse("2026-01-01T10:00:00Z")
        );
        this.userId = user.getId();

        this.service = new ChangePasswordService(
            userRepository,
            userCredentialRepository,
            passwordHasher,
            passwordResetTokenRepository,
            emailOutbox,
            Clock.fixed(NOW, ZoneOffset.UTC),
            auditLog
        );
    }

    @Test
    void shouldSaveNewHashWhenCurrentPasswordMatches() {
        // Given
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userCredentialRepository.findPasswordHashByUserId(userId))
            .thenReturn(Optional.of(CURRENT_HASH));
        when(passwordHasher.matches(CURRENT_PASSWORD, CURRENT_HASH)).thenReturn(true);
        when(passwordHasher.hash(NEW_PASSWORD)).thenReturn(NEW_HASH);

        // When
        service.execute(
            new ChangePasswordCommand(userId, CURRENT_PASSWORD, NEW_PASSWORD)
        );

        // Then
        verify(userCredentialRepository).save(userId, NEW_HASH);
        verify(passwordResetTokenRepository).deleteUnusedByUserId(userId);

        ArgumentCaptor<EmailMessage> message = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailOutbox).enqueue(message.capture());
        assertThat(message.getValue().template()).isEqualTo(EmailTemplate.PASSWORD_CHANGED);
        assertThat(message.getValue().to()).isEqualTo(user.getEmail());
        assertThat(auditLog.single().action()).isEqualTo(AuditAction.PASSWORD_CHANGED);
        assertThat(auditLog.single().actorId()).contains(userId);
    }

    @Test
    void shouldRejectWrongCurrentPasswordWithoutSaving() {
        // Given
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userCredentialRepository.findPasswordHashByUserId(userId))
            .thenReturn(Optional.of(CURRENT_HASH));
        when(passwordHasher.matches("WrongPassword123", CURRENT_HASH)).thenReturn(false);

        ChangePasswordCommand command =
            new ChangePasswordCommand(userId, "WrongPassword123", NEW_PASSWORD);

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(InvalidCurrentPasswordException.class);

        verify(passwordHasher, never()).hash(anyString());
        verify(userCredentialRepository, never()).save(any(), any());
        verify(emailOutbox, never()).enqueue(any());
        assertThat(auditLog.events()).isEmpty();
    }

    @Test
    void shouldRejectMissingCurrentPasswordWithoutSaving() {
        // Given
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userCredentialRepository.findPasswordHashByUserId(userId))
            .thenReturn(Optional.of(CURRENT_HASH));

        ChangePasswordCommand command =
            new ChangePasswordCommand(userId, null, NEW_PASSWORD);

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(InvalidCurrentPasswordException.class);

        verify(userCredentialRepository, never()).save(any(), any());
    }

    @Test
    void shouldRejectTooShortNewPasswordBeforeAnyLookup() {
        ChangePasswordCommand command =
            new ChangePasswordCommand(userId, CURRENT_PASSWORD, "short");

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(IllegalArgumentException.class);

        verify(userRepository, never()).findById(any());
        verify(userCredentialRepository, never()).save(any(), any());
    }

    @Test
    void shouldThrowWhenUserDoesNotExist() {
        // Given
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        ChangePasswordCommand command =
            new ChangePasswordCommand(userId, CURRENT_PASSWORD, NEW_PASSWORD);

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(UserNotFoundException.class);

        verify(userCredentialRepository, never()).save(any(), any());
    }

    @Test
    void shouldThrowWhenCredentialsAreMissing() {
        // Given
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userCredentialRepository.findPasswordHashByUserId(userId))
            .thenReturn(Optional.empty());

        ChangePasswordCommand command =
            new ChangePasswordCommand(userId, CURRENT_PASSWORD, NEW_PASSWORD);

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(IllegalStateException.class);

        verify(userCredentialRepository, never()).save(any(), any());
    }

    @Test
    void shouldNotExposePasswordsInCommandToString() {
        ChangePasswordCommand command =
            new ChangePasswordCommand(userId, CURRENT_PASSWORD, NEW_PASSWORD);

        assertThat(command.toString())
            .doesNotContain(CURRENT_PASSWORD)
            .doesNotContain(NEW_PASSWORD);
    }
}
