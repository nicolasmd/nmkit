
package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import java.util.Map;
import java.util.UUID;

import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Import(AuthControllerIntegrationTest.TestWebConfiguration.class)
class AuthControllerIntegrationTest {

    private static final String PASSWORD = "MySecurePassword123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CreateUserUseCase createUserUseCase;

    private String email;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Container
    static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:17");

    @BeforeEach
    void setUp() {
        email = UUID.randomUUID() + "@example.com";

        createUserUseCase.execute(
            new CreateUserCommand(
                email,
                "John",
                "Doe",
                PASSWORD
            )
        );
    }

    @Test
    void shouldAuthenticateUserAndCreateSession() throws Exception {
        // Given
        MockHttpSession anonymousSession = new MockHttpSession();
        String originalSessionId = anonymousSession.getId();

        // When
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .session(anonymousSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "email": "%s",
                        "password": "%s"
                    }
                    """.formatted(email, PASSWORD)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(email))
            .andReturn();

        // Then
        MockHttpSession authenticatedSession =
            (MockHttpSession) result.getRequest().getSession(false);

        assertThat(authenticatedSession).isNotNull();
        assertThat(authenticatedSession.getId())
            .isNotEqualTo(originalSessionId);

        // Verify that authentication is restored on the next request.
        mockMvc.perform(get("/api/test/protected")
                .session(authenticatedSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value(email));
    }

    @Test
    void shouldRejectLoginWithInvalidPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "email": "%s",
                        "password": "WrongPassword123"
                    }
                    """.formatted(email)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectLoginWithUnknownEmail() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "email": "unknown@example.com",
                        "password": "%s"
                    }
                    """.formatted(PASSWORD)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectLoginWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "email": "%s",
                        "password": "%s"
                    }
                    """.formatted(email, PASSWORD)))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectLoginWithInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "email": "invalid-email",
                        "password": ""
                    }
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldAllowCsrfTokenRefreshAfterLogin() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "email": "%s",
                        "password": "%s"
                    }
                    """.formatted(email, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn();

        MockHttpSession session =
            (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(get("/api/auth/csrf")
                .session(session))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldRegisterUser() throws Exception {
        String newEmail = UUID.randomUUID() + "@example.com";

        mockMvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "email": "%s",
                        "firstName": "Jane",
                        "lastName": "Smith",
                        "password": "%s"
                    }
                    """.formatted(newEmail, PASSWORD)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.email").value(newEmail))
            .andExpect(jsonPath("$.firstName").value("Jane"))
            .andExpect(jsonPath("$.lastName").value("Smith"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void shouldReturnCurrentUserAfterLogin() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "email": "%s",
                        "password": "%s"
                    }
                    """.formatted(email, PASSWORD)))
            .andExpect(status().isOk())
            .andReturn();

        MockHttpSession session =
            (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(get("/api/auth/me")
                .session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.firstName").value("John"))
            .andExpect(jsonPath("$.lastName").value("Doe"))
            .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void shouldRejectCurrentUserWhenAnonymous() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldCreateUserLoginAndLogout() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "email": "%s",
                        "password": "%s"
                    }
                    """.formatted(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();
                    
        MockHttpSession session =
            (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(post("/api/auth/logout")
            .session(session))
            .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/logout")
            .with(csrf())
            .session(session))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/auth/me")
            .with(csrf())
            .session(session))
            .andExpect(status().isUnauthorized());
    }

    @TestConfiguration
    static class TestWebConfiguration {

        @Bean
        ProtectedTestController protectedTestController() {
            return new ProtectedTestController();
        }
    }

    @RestController
    static class ProtectedTestController {

        @GetMapping("/api/test/protected")
        Map<String, String> protectedEndpoint(
            Authentication authentication
        ) {
            return Map.of("name", authentication.getName());
        }
    }
}
