package com.aiplatform.middleware.application.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.user.InvalidUnsubscribeTokenException;
import com.aiplatform.middleware.application.port.in.user.unsubscribe.UnsubscribeFromMarketingEmailsCommand;
import com.aiplatform.middleware.application.port.out.user.UnsubscribeTokenSigner;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;

@ExtendWith(MockitoExtension.class)
class UnsubscribeFromMarketingEmailsServiceTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");

    @Mock
    private UnsubscribeTokenSigner signer;

    @Mock
    private UserRepository userRepository;

    private UnsubscribeFromMarketingEmailsService service() {
        return new UnsubscribeFromMarketingEmailsService(signer, userRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static User user() {
        return User.create(new Email("john@acme.com"), "John", "Doe", NOW.minusSeconds(86_400));
    }

    @Test
    void shouldUnsubscribeUserIdentifiedByToken() {
        User user = user();
        when(signer.verify("tok")).thenReturn(Optional.of(user.getId()));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        service().execute(new UnsubscribeFromMarketingEmailsCommand("tok"));

        assertThat(user.acceptsMarketingEmails()).isFalse();
        assertThat(user.getMarketingEmailsUnsubscribedAt()).contains(NOW);
        verify(userRepository).save(user);
    }

    @Test
    void shouldBeIdempotentForAlreadyUnsubscribedUser() {
        User user = user();
        user.unsubscribeFromMarketingEmails(NOW.minusSeconds(60));
        when(signer.verify("tok")).thenReturn(Optional.of(user.getId()));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        service().execute(new UnsubscribeFromMarketingEmailsCommand("tok"));

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldIgnoreDeletedAccount() {
        User user = user();
        when(signer.verify("tok")).thenReturn(Optional.of(user.getId()));
        when(userRepository.findById(user.getId())).thenReturn(Optional.empty());

        service().execute(new UnsubscribeFromMarketingEmailsCommand("tok"));

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvalidToken() {
        when(signer.verify("forged")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().execute(new UnsubscribeFromMarketingEmailsCommand("forged")))
            .isInstanceOf(InvalidUnsubscribeTokenException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldMaskTokenInToString() {
        assertThat(new UnsubscribeFromMarketingEmailsCommand("secret-token").toString())
            .doesNotContain("secret-token");
    }
}
