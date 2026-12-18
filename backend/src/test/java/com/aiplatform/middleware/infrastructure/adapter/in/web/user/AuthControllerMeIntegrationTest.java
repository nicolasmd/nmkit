package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * Endpoints where the authenticated user acts on their own account:
 * GET and PATCH /api/auth/me, POST /api/auth/me/password.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AuthControllerMeIntegrationTest {

    private static final String PASSWORD = "MySecurePassword123";
    private static final String NEW_PASSWORD = "MyNewSecurePassword456";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CreateUserUseCase createUserUseCase;

    @Autowired
    private UserRepository userRepository;

    @Autowired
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

    private String email;
    private UserId userId;
    private AuthenticatedUser principal;

    @BeforeEach
    void setUp() {
        email = UUID.randomUUID() + "@example.com";

        userId = UserId.from(createUserUseCase
            .execute(new CreateUserCommand(email, "John", "Doe", PASSWORD))
            .id());

        String hash = userCredentialRepository
            .findPasswordHashByUserId(userId)
            .orElseThrow();

        // @WithMockUser would give a Spring User, not our AuthenticatedUser:
        // the controller needs getUserId(), so we inject the real principal type.
        principal = new AuthenticatedUser(userId, new Email(email), hash, true);
    }

    // ---------- GET /api/auth/me ----------

    @Test
    void shouldTellWhetherCurrentUserIsPlatformAdmin() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(user(principal)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.platformAdmin").value(false));

        User persisted = userRepository.findById(userId).orElseThrow();
        persisted.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, Instant.now());
        userRepository.save(persisted);

        // A role change closes the session (SessionRevalidationFilter): the admin logs in again.
        AuthenticatedUser admin = new AuthenticatedUser(
            userId, new Email(email), principal.getPassword(), true, true);
        mockMvc.perform(get("/api/auth/me").with(user(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.platformAdmin").value(true));
    }

    // ---------- PATCH /api/auth/me ----------

    @Test
    void shouldUpdateCurrentUser() throws Exception {
        mockMvc.perform(patch("/api/auth/me")
                .with(user(principal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "firstName": "Kelly", "lastName": "Stoire" }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(userId.value().toString()))
            .andExpect(jsonPath("$.firstName").value("Kelly"))
            .andExpect(jsonPath("$.lastName").value("Stoire"));

        User persisted = userRepository.findById(userId).orElseThrow();
        assertThat(persisted.getFirstName()).isEqualTo("Kelly");
        assertThat(persisted.getLastName()).isEqualTo("Stoire");
    }

    @Test
    void shouldRejectBlankName() throws Exception {
        mockMvc.perform(patch("/api/auth/me")
                .with(user(principal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "firstName": " ", "lastName": "Stoire" }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("firstName"));
    }

    @Test
    void shouldRejectUpdateWithoutAuthentication() throws Exception {
        mockMvc.perform(patch("/api/auth/me")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "firstName": "Kelly", "lastName": "Stoire" }
                    """))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectUpdateWithoutCsrfToken() throws Exception {
        mockMvc.perform(patch("/api/auth/me")
                .with(user(principal))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "firstName": "Kelly", "lastName": "Stoire" }
                    """))
            .andExpect(status().isForbidden());
    }

    // ---------- POST /api/auth/me/password ----------

    @Test
    void shouldChangePasswordAndLoginWithNewOne() throws Exception {
        mockMvc.perform(post("/api/auth/me/password")
                .with(user(principal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(passwordBody(PASSWORD, NEW_PASSWORD)))
            .andExpect(status().isNoContent());

        login(NEW_PASSWORD).andExpect(status().isOk());
        login(PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectWrongCurrentPassword() throws Exception {
        mockMvc.perform(post("/api/auth/me/password")
                .with(user(principal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(passwordBody("WrongPassword123", NEW_PASSWORD)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid current password"));

        login(PASSWORD).andExpect(status().isOk());
    }

    @Test
    void shouldRejectTooShortNewPassword() throws Exception {
        mockMvc.perform(post("/api/auth/me/password")
                .with(user(principal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(passwordBody(PASSWORD, "short")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("newPassword"));
    }

    @Test
    void shouldRejectPasswordChangeWithoutAuthentication() throws Exception {
        mockMvc.perform(post("/api/auth/me/password")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(passwordBody(PASSWORD, NEW_PASSWORD)))
            .andExpect(status().isUnauthorized());
    }

    private ResultActions login(String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "email": "%s", "password": "%s" }
                """.formatted(email, password)));
    }

    private static String passwordBody(String currentPassword, String newPassword) {
        return """
            { "currentPassword": "%s", "newPassword": "%s" }
            """.formatted(currentPassword, newPassword);
    }
}
