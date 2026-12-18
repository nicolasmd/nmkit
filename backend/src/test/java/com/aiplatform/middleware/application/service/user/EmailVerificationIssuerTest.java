package com.aiplatform.middleware.application.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.out.email.EmailMessage;
import com.aiplatform.middleware.application.port.out.email.EmailOutbox;
import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.SecureTokenGenerator;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.EmailVerificationToken;
import com.aiplatform.middleware.domain.user.User;

@ExtendWith(MockitoExtension.class)
class EmailVerificationIssuerTest {

    private static final Instant NOW = Instant.parse("2026-01-02T10:00:00Z");

    @Mock
    private EmailVerificationTokenRepository tokenRepository;

    @Mock
    private SecureTokenGenerator tokenGenerator;

    @Mock
    private EmailOutbox emailOutbox;

    @Test
    void shouldStoreTokenHashAndEnqueueEmailWithRawToken() {
        EmailVerificationIssuer issuer = new EmailVerificationIssuer(
            tokenRepository, tokenGenerator, emailOutbox, Duration.ofHours(24)
        );
        User user = User.create(new Email("john@acme.com"), "John", "Doe", NOW);
        when(tokenGenerator.generate()).thenReturn("raw-token");

        issuer.issue(user, NOW);

        ArgumentCaptor<EmailVerificationToken> token = ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(tokenRepository).save(token.capture());
        assertThat(token.getValue().getUserId()).isEqualTo(user.getId());
        assertThat(token.getValue().getTokenHash()).isEqualTo(EmailVerificationToken.hashOf("raw-token"));
        assertThat(token.getValue().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofHours(24)));

        ArgumentCaptor<EmailMessage> message = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailOutbox).enqueue(message.capture());
        assertThat(message.getValue().to()).isEqualTo(user.getEmail());
        assertThat(message.getValue().template()).isEqualTo(EmailTemplate.EMAIL_VERIFICATION);
        assertThat(message.getValue().params())
            .containsEntry("firstName", "John")
            .containsEntry("token", "raw-token");
    }
}
