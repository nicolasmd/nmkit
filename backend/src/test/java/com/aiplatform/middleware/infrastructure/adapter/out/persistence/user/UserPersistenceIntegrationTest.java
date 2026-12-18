package com.aiplatform.middleware.infrastructure.adapter.out.persistence.user;

import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserResult;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.user.PasswordHasher;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

@SpringBootTest
@Testcontainers
public class UserPersistenceIntegrationTest {

    @Autowired
    private CreateUserUseCase createUserUseCase;

    @Autowired
    private UserJpaRepository userJpaRepository;

    @Autowired
    private UserCredentialJpaRepository userCredentialJpaRepository;

    @Autowired
    private PasswordHasher passwordHasher;

    @Autowired
    private UserRepository userRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Container
    static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:17");

    @Test
    void shouldStartApplicationContext() {
    }

    @Test
    void shouldCreateUser() {
        // Given
        String rawPassword = "ABC123456789";
        CreateUserCommand command =
            new CreateUserCommand(
                "johndoe@acme.com",
                "John",
                "Doe",
                rawPassword
            );

        // When
        CreateUserResult result =
            createUserUseCase.execute(command);

        // Then
        assertThat(result.id()).isNotNull();
        assertThat(result.email()).isEqualTo("johndoe@acme.com");
        assertThat(result.status().name()).isEqualTo("ACTIVE");
        assertThat(result.firstName()).isEqualTo("John");
        assertThat(result.lastName()).isEqualTo("Doe");
        assertThat(result.createdAt()).isNotNull();

        UserJpaEntity persistedUser =
            userJpaRepository.findById(result.id())
                .orElseThrow();

        assertThat(persistedUser.getId()).isEqualTo(result.id());
        assertThat(persistedUser.getEmail()).isEqualTo("johndoe@acme.com");
        assertThat(persistedUser.getStatus()).isEqualTo("ACTIVE");
        assertThat(persistedUser.getFirstName()).isEqualTo("John");
        assertThat(persistedUser.getLastName()).isEqualTo("Doe");

        assertThat(persistedUser.getCreatedAt())
            .isCloseTo(result.createdAt(), within(1, ChronoUnit.MICROS));

        assertThat(persistedUser.getUpdatedAt())
            .isCloseTo(result.createdAt(), within(1, ChronoUnit.MICROS));

        UserCredentialJpaEntity persistedCredential =
            userCredentialJpaRepository.findById(result.id())
                .orElseThrow();

        assertThat(persistedCredential.getUserId()).isEqualTo(result.id());
        assertThat(persistedCredential.getPasswordHash())
            .isNotEqualTo(rawPassword)
            .startsWith("$argon2id$");
        assertThat(passwordHasher.matches(rawPassword, persistedCredential.getPasswordHash()))
            .isTrue();
    }

    private CreateUserResult createUser(String email) {
        return createUserUseCase.execute(
            new CreateUserCommand(email, "John", "Doe", "ABC123456789")
        );
    }

    private static String uniqueEmail() {
        return UUID.randomUUID() + "@acme.com";
    }

    @Test
    void shouldReturnTrueWhenUserExistsById() {
        // Given
        CreateUserResult result = createUser(uniqueEmail());

        // When
        boolean exists = userRepository.existsById(UserId.from(result.id()));

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    void shouldReturnFalseWhenUserDoesNotExistById() {
        // When
        boolean exists = userRepository.existsById(UserId.generate());

        // Then
        assertThat(exists).isFalse();
    }

    @Test
    void shouldFindUserById() {
        // Given
        String email = uniqueEmail();
        CreateUserResult result = createUser(email);

        // When
        Optional<User> found = userRepository.findById(UserId.from(result.id()));

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getId().value()).isEqualTo(result.id());
        assertThat(found.get().getEmail().value()).isEqualTo(email);
        assertThat(found.get().getFirstName()).isEqualTo("John");
        assertThat(found.get().getLastName()).isEqualTo("Doe");
        assertThat(found.get().isActive()).isTrue();
    }

    @Test
    void shouldReturnEmptyWhenUserNotFoundById() {
        assertThat(userRepository.findById(UserId.generate())).isEmpty();
    }

    @Test
    void shouldFindUserByEmail() {
        // Given
        String email = uniqueEmail();
        CreateUserResult result = createUser(email);

        // When
        Optional<User> found = userRepository.findByEmail(new Email(email));

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getId().value()).isEqualTo(result.id());
    }

    @Test
    void shouldReturnEmptyWhenUserNotFoundByEmail() {
        assertThat(userRepository.findByEmail(new Email(uniqueEmail()))).isEmpty();
    }

    @Test
    void shouldTellWhetherEmailExists() {
        // Given
        String email = uniqueEmail();
        createUser(email);

        // Then
        assertThat(userRepository.existsByEmail(new Email(email))).isTrue();
        assertThat(userRepository.existsByEmail(new Email(uniqueEmail()))).isFalse();
    }
}
