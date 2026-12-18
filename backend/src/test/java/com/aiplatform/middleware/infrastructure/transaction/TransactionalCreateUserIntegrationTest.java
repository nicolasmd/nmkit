package com.aiplatform.middleware.infrastructure.transaction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.persistence.user.UserJpaRepository;

/**
 * Checks that creating a user is atomic: if saving the credentials fails,
 * the user row written just before must be rolled back.
 */
@SpringBootTest
@Testcontainers
class TransactionalCreateUserIntegrationTest {

    @Autowired
    private CreateUserUseCase createUserUseCase;

    @Autowired
    private UserJpaRepository userJpaRepository;

    @MockitoBean
    private UserCredentialRepository userCredentialRepository;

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
    void shouldRollbackUserWhenCredentialSaveFails() {
        // Given
        CreateUserCommand command =
            new CreateUserCommand(
                "rollback@acme.com",
                "John",
                "Doe",
                "ABC123456789"
            );

        doThrow(new RuntimeException("Database error"))
            .when(userCredentialRepository)
            .save(any(UserId.class), anyString());

        // When / Then
        assertThatThrownBy(() -> createUserUseCase.execute(command))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("error");

        assertThat(userJpaRepository.existsByEmail("rollback@acme.com"))
            .isFalse();
    }
}
