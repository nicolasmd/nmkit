package com.aiplatform.middleware.application.service.passwordreset;

import static org.assertj.core.api.Assertions.assertThat;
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

import com.aiplatform.middleware.application.port.in.user.passwordreset.request.RequestPasswordResetCommand;
import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.PasswordResetTokenRepository;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PasswordResetToken;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.support.TestUsers;

@ExtendWith(MockitoExtension.class)
class RequestPasswordResetServiceTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");

    @Mock private UserRepository userRepository;
    @Mock private PasswordResetTokenRepository tokenRepository;
    @Mock private SecureTokenGenerator tokenGenerator;
    @Mock private EmailOutbox emailOutbox;

    private RequestPasswordResetService service;
    private final User user = TestUsers.user("jane@acme.com");

    @BeforeEach
    void setUp() {
        service = new RequestPasswordResetService(
            userRepository, tokenRepository, tokenGenerator, emailOutbox,
            Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofHours(1), Duration.ofMinutes(1)
        );
    }

    @Test
    void shouldSendAResetLinkToAnActiveAccount() {
        when(userRepository.findByEmail(new Email("jane@acme.com"))).thenReturn(Optional.of(user));
        when(tokenRepository.findLatestCreatedAtByUserId(user.getId())).thenReturn(Optional.empty());
        when(tokenGenerator.generate()).thenReturn("raw-token");

        service.execute(new RequestPasswordResetCommand(" Jane@acme.com "));

        verify(tokenRepository).deleteUnusedByUserId(user.getId());
        ArgumentCaptor<PasswordResetToken> token = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).save(token.capture());
        assertThat(token.getValue().getTokenHash()).isEqualTo(SecretTokens.hashOf("raw-token"));
        assertThat(token.getValue().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofHours(1)));

        ArgumentCaptor<EmailMessage> message = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailOutbox).enqueue(message.capture());
        assertThat(message.getValue().template()).isEqualTo(EmailTemplate.PASSWORD_RESET);
        assertThat(message.getValue().to()).isEqualTo(user.getEmail());
        assertThat(message.getValue().params()).containsEntry("token", "raw-token");
    }

    @Test
    void shouldDoNothingForAnUnknownEmail() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        service.execute(new RequestPasswordResetCommand("nobody@acme.com"));

        verifyNoInteractions(tokenRepository, emailOutbox);
    }

    @Test
    void shouldDoNothingForAnInvalidEmail() {
        service.execute(new RequestPasswordResetCommand("not-an-email"));

        verifyNoInteractions(userRepository, tokenRepository, emailOutbox);
    }

    @Test
    void shouldDoNothingForAnInactiveAccount() {
        user.deactivate(NOW);
        when(userRepository.findByEmail(any())).thenReturn(Optional.of(user));

        service.execute(new RequestPasswordResetCommand("jane@acme.com"));

        verifyNoInteractions(tokenRepository, emailOutbox);
    }

    @Test
    void shouldSilentlyIgnoreARequestTooSoonAfterThePreviousOne() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.of(user));
        when(tokenRepository.findLatestCreatedAtByUserId(user.getId()))
            .thenReturn(Optional.of(NOW.minusSeconds(30)));

        service.execute(new RequestPasswordResetCommand("jane@acme.com"));

        verify(tokenRepository, never()).save(any());
        verifyNoInteractions(emailOutbox);
    }
}
