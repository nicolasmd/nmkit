package com.aiplatform.middleware.application.service.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserResult;
import com.aiplatform.middleware.application.port.in.user.EmailAlreadyUsedException;
import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.domain.user.UserStatus;

@ExtendWith(MockitoExtension.class)
public class CreateUserServiceTest {

    private static final String RAW_PASSWORD = "ABC123456789";
    private static final String HASHED_PASSWORD = "$argon2id$hashed";

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserCredentialRepository userCredentialRepository;

    @Mock
    private PasswordHasher passwordHasher;

    @Mock
    private EmailVerificationIssuer emailVerificationIssuer;

    private CreateUserCommand command;
    private Clock fixed;
    private CreateUserService service;

    @BeforeEach
    void setup() {
        this.command = new CreateUserCommand(
            "JohnDoe@Acme.com",
            "John",
            "Doe",
            RAW_PASSWORD
        );
        Instant instant = Instant.parse("2026-01-01T10:00:00Z");
        this.fixed = Clock.fixed(instant, ZoneId.of("Europe/Paris"));
        this.service = new CreateUserService(
            this.userRepository,
            this.userCredentialRepository,
            this.passwordHasher,
            this.emailVerificationIssuer,
            this.fixed
        );
    }

    @Test
    void shouldSaveUserInRepository() {
        when(passwordHasher.hash(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        CreateUserResult result = service.execute(command);

        verify(userRepository).save(captor.capture());

        User savedUser = captor.getValue();

        assertThat(savedUser.getId()).isNotNull();
        assertThat(savedUser.getEmail().value()).isEqualTo("johndoe@acme.com");
        assertThat(savedUser.getFirstName()).isEqualTo("John");
        assertThat(savedUser.getLastName()).isEqualTo("Doe");
        assertThat(savedUser.getStatus().name()).isEqualTo(UserStatus.ACTIVE.name());
        assertThat(savedUser.getCreatedAt()).isEqualTo(fixed.instant());
        assertThat(savedUser.getUpdatedAt()).isEqualTo(fixed.instant());

        assertThat(result.id()).isEqualTo(savedUser.getId().value());
        assertThat(result.email()).isEqualTo("johndoe@acme.com");
        assertThat(result.firstName()).isEqualTo("John");
        assertThat(result.lastName()).isEqualTo("Doe");
        assertThat(result.status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(result.createdAt()).isEqualTo(fixed.instant());
    }

    @Test
    void shouldSaveHashedPasswordForCreatedUser() {
        when(passwordHasher.hash(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);

        CreateUserResult result = service.execute(command);

        verify(passwordHasher).hash(RAW_PASSWORD);
        verify(userCredentialRepository).save(
            UserId.from(result.id()),
            HASHED_PASSWORD
        );
    }

    @Test
    void shouldIssueVerificationEmailForCreatedUser() {
        when(passwordHasher.hash(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);

        CreateUserResult result = service.execute(command);

        verify(emailVerificationIssuer).issue(captor.capture(), org.mockito.ArgumentMatchers.eq(fixed.instant()));
        assertThat(captor.getValue().getId().value()).isEqualTo(result.id());
        assertThat(captor.getValue().isEmailVerified()).isFalse();
    }

    @Test
    void shouldNotIssueVerificationWhenCredentialSaveFails() {
        when(passwordHasher.hash(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        doThrow(new RuntimeException("Database error"))
            .when(userCredentialRepository)
            .save(any(UserId.class), anyString());

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(RuntimeException.class);

        verifyNoInteractions(emailVerificationIssuer);
    }

    @Test
    void shouldRejectEmailAlreadyUsed() {
        when(userRepository.existsByEmail(new Email("johndoe@acme.com")))
            .thenReturn(true);

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(EmailAlreadyUsedException.class)
            .hasMessageContaining("johndoe@acme.com");

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordHasher, userCredentialRepository, emailVerificationIssuer);
    }

    @Test
    void shouldPropagateExceptionWhenUserSaveFails() {
        doThrow(new RuntimeException("Database error"))
            .when(userRepository)
            .save(any(User.class));

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("error");

        verifyNoInteractions(userCredentialRepository);
    }

    @Test
    void shouldPropagateExceptionWhenCredentialSaveFails() {
        when(passwordHasher.hash(RAW_PASSWORD)).thenReturn(HASHED_PASSWORD);
        doThrow(new RuntimeException("Database error"))
            .when(userCredentialRepository)
            .save(any(UserId.class), anyString());

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("error");
    }
}
