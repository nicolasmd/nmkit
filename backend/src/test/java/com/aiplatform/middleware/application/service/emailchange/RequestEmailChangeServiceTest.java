package com.aiplatform.middleware.application.service.emailchange;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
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
import com.aiplatform.middleware.application.port.in.user.EmailChangeRequestTooSoonException;
import com.aiplatform.middleware.application.port.in.user.EmailUnchangedException;
import com.aiplatform.middleware.application.port.in.user.InvalidCurrentPasswordException;
import com.aiplatform.middleware.application.port.in.user.emailchange.request.RequestEmailChangeCommand;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.EmailChangeRequestRepository;
import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.EmailChangeRequest;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.support.TestUsers;

@ExtendWith(MockitoExtension.class)
class RequestEmailChangeServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private static final String PASSWORD = "CurrentPassword123";
    private static final Email NEW_EMAIL = new Email("jane@new.com");

    @Mock private UserRepository userRepository;
    @Mock private UserCredentialRepository credentialRepository;
    @Mock private PasswordHasher passwordHasher;
    @Mock private EmailChangeRequestRepository requestRepository;
    @Mock private SecureTokenGenerator tokenGenerator;
    @Mock private EmailOutbox emailOutbox;

    private RequestEmailChangeService service;
    private final User user = TestUsers.user("jane@old.com");

    @BeforeEach
    void setUp() {
        service = new RequestEmailChangeService(
            userRepository, credentialRepository, passwordHasher, requestRepository, tokenGenerator,
            emailOutbox, Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofHours(24), Duration.ofMinutes(1)
        );
        // Lenient: not every test reaches the lookups
        lenient().when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        lenient().when(credentialRepository.findPasswordHashByUserId(user.getId())).thenReturn(Optional.of("hash"));
    }

    private RequestEmailChangeCommand command(String newEmail, String password) {
        return new RequestEmailChangeCommand(user.getId(), newEmail, password);
    }

    @Test
    void shouldSendAConfirmationLinkToTheNewAddress() {
        when(passwordHasher.matches(PASSWORD, "hash")).thenReturn(true);
        when(requestRepository.findLatestCreatedAtByUserId(user.getId())).thenReturn(Optional.empty());
        when(tokenGenerator.generate()).thenReturn("raw-token");

        service.execute(command("Jane@New.com", PASSWORD));

        verify(requestRepository).deleteUnusedByUserId(user.getId());
        ArgumentCaptor<EmailChangeRequest> request = ArgumentCaptor.forClass(EmailChangeRequest.class);
        verify(requestRepository).save(request.capture());
        assertThat(request.getValue().getNewEmail()).isEqualTo(NEW_EMAIL);

        ArgumentCaptor<EmailMessage> message = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailOutbox).enqueue(message.capture());
        assertThat(message.getValue().to()).isEqualTo(NEW_EMAIL);
        assertThat(message.getValue().template()).isEqualTo(EmailTemplate.EMAIL_CHANGE_CONFIRMATION);
        assertThat(message.getValue().params()).containsEntry("token", "raw-token");

        // The account keeps its address until confirmation
        assertThat(user.getEmail()).isEqualTo(new Email("jane@old.com"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectAWrongPasswordBeforeCheckingTheAddress() {
        when(passwordHasher.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.execute(command("jane@new.com", "wrong")))
            .isInstanceOf(InvalidCurrentPasswordException.class);

        verify(userRepository, never()).existsByEmail(any());
        verifyNoInteractions(requestRepository, emailOutbox);
    }

    @Test
    void shouldRejectAMissingPassword() {
        assertThatThrownBy(() -> service.execute(command("jane@new.com", null)))
            .isInstanceOf(InvalidCurrentPasswordException.class);
    }

    @Test
    void shouldRejectTheCurrentAddress() {
        when(passwordHasher.matches(PASSWORD, "hash")).thenReturn(true);

        assertThatThrownBy(() -> service.execute(command("JANE@old.com", PASSWORD)))
            .isInstanceOf(EmailUnchangedException.class);
    }

    @Test
    void shouldRejectAnAddressUsedByAnotherAccount() {
        when(passwordHasher.matches(PASSWORD, "hash")).thenReturn(true);
        when(userRepository.existsByEmail(NEW_EMAIL)).thenReturn(true);

        assertThatThrownBy(() -> service.execute(command("jane@new.com", PASSWORD)))
            .isInstanceOf(EmailAlreadyUsedException.class);
        verifyNoInteractions(emailOutbox);
    }

    @Test
    void shouldRejectARequestTooSoonAfterThePreviousOne() {
        when(passwordHasher.matches(PASSWORD, "hash")).thenReturn(true);
        when(requestRepository.findLatestCreatedAtByUserId(user.getId()))
            .thenReturn(Optional.of(NOW.minusSeconds(20)));

        assertThatThrownBy(() -> service.execute(command("jane@new.com", PASSWORD)))
            .isInstanceOfSatisfying(EmailChangeRequestTooSoonException.class,
                exception -> assertThat(exception.getRetryAfter()).isEqualTo(Duration.ofSeconds(40)));
        verifyNoInteractions(emailOutbox);
    }

    @Test
    void shouldNotExposeThePasswordInCommandToString() {
        assertThat(command("jane@new.com", PASSWORD).toString()).doesNotContain(PASSWORD);
    }
}
