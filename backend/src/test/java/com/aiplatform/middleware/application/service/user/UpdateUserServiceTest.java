package com.aiplatform.middleware.application.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.user.update.UpdateUserCommand;
import com.aiplatform.middleware.application.port.in.user.update.UpdateUserResult;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
public class UpdateUserServiceTest {

    @Mock
    private UserRepository userRepository;

    private UpdateUserService updateUserService;
    private User existingUser;
    private UserId userId;
    private Instant instant;

    @BeforeEach
    void setup() {
        this.instant = Instant.parse("2026-01-01T10:00:00Z");
        Clock fixed = Clock.fixed(instant, ZoneId.of("Europe/Paris"));

        this.existingUser = User.create(
            new Email("JohnDoe@Acme.com"),
            "John",
            "Doe",
            instant.minusSeconds(3600)
        );
        this.userId = existingUser.getId();

        this.updateUserService = new UpdateUserService(userRepository, fixed);
    }

    @Test
    void shouldUpdateUserInRepository() {
        // Given
        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));

        UpdateUserCommand command = new UpdateUserCommand(
            userId, 
            "Kelly", 
            "Stoire"
        );
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        // When
        UpdateUserResult updateUserResult = updateUserService.execute(command);

        // Then
        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();

        assertThat(savedUser.getId()).isEqualTo(userId);
        assertThat(savedUser.getFirstName()).isEqualTo("Kelly");
        assertThat(savedUser.getLastName()).isEqualTo("Stoire");

        assertThat(updateUserResult.firstName()).isEqualTo("Kelly");
        assertThat(updateUserResult.lastName()).isEqualTo("Stoire");
    }

    @Test
    void shouldSetUpdatedAtFromClockAndKeepCreatedAt() {
        // Given
        Instant createdAt = existingUser.getCreatedAt();
        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));

        // When
        UpdateUserResult result = updateUserService.execute(
            new UpdateUserCommand(userId, "Kelly", "Stoire")
        );

        // Then
        assertThat(result.updatedAt()).isEqualTo(instant);
        assertThat(result.createdAt()).isEqualTo(createdAt);
    }

    @Test
    void shouldThrowWhenUserDoesNotExist() {
        // Given
        UserId unknownUserId = UserId.generate();
        when(userRepository.findById(unknownUserId)).thenReturn(Optional.empty());

        UpdateUserCommand command = new UpdateUserCommand(
            unknownUserId,
            "Kelly",
            "Stoire"
        );

        // When / Then
        assertThatThrownBy(() -> updateUserService.execute(command))
            .isInstanceOf(UserNotFoundException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectBlankNameWithoutSaving() {
        // Given
        when(userRepository.findById(userId)).thenReturn(Optional.of(existingUser));

        UpdateUserCommand command = new UpdateUserCommand(userId, "   ", "Stoire");

        // When / Then
        assertThatThrownBy(() -> updateUserService.execute(command))
            .isInstanceOf(IllegalArgumentException.class);

        verify(userRepository, never()).save(any());
    }
}
