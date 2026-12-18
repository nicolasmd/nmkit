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

import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.in.user.emailpreferences.UpdateEmailPreferencesCommand;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
class UpdateEmailPreferencesServiceTest {

    private static final Instant NOW = Instant.parse("2026-03-01T10:00:00Z");

    @Mock
    private UserRepository userRepository;

    private UpdateEmailPreferencesService service() {
        return new UpdateEmailPreferencesService(userRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private User givenUser() {
        User user = User.create(new Email("john@acme.com"), "John", "Doe", NOW.minusSeconds(86_400));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    void shouldOptOut() {
        User user = givenUser();

        service().execute(new UpdateEmailPreferencesCommand(user.getId(), false));

        assertThat(user.acceptsMarketingEmails()).isFalse();
        verify(userRepository).save(user);
    }

    @Test
    void shouldOptBackIn() {
        User user = givenUser();
        user.unsubscribeFromMarketingEmails(NOW.minusSeconds(60));

        service().execute(new UpdateEmailPreferencesCommand(user.getId(), true));

        assertThat(user.acceptsMarketingEmails()).isTrue();
        verify(userRepository).save(user);
    }

    @Test
    void shouldNotSaveWhenNothingChanges() {
        User user = givenUser();

        service().execute(new UpdateEmailPreferencesCommand(user.getId(), true));

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenUserDoesNotExist() {
        UserId unknown = UserId.generate();
        when(userRepository.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().execute(new UpdateEmailPreferencesCommand(unknown, false)))
            .isInstanceOf(UserNotFoundException.class);
    }
}
