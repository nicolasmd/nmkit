package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import static com.aiplatform.middleware.support.AccountTestClient.PASSWORD;
import static com.aiplatform.middleware.support.AccountTestClient.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;
import com.aiplatform.middleware.support.AccountTestClient;

/**
 * Sessions are re-checked against the account on each request: a password
 * change keeps the current session but closes the others, a deactivated user
 * loses access at once.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class SessionRevalidationIntegrationTest {

    private static final String NEW_PASSWORD = "MyNewSecurePassword456";

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    private AccountTestClient client;
    private String email;

    @BeforeEach
    void setUp() throws Exception {
        client = new AccountTestClient(mockMvc);
        email = uniqueEmail();
        client.register(email);
    }

    @Test
    void shouldKeepTheCurrentSessionAndCloseTheOthersAfterAPasswordChange() throws Exception {
        MockHttpSession current = client.loginSession(email, PASSWORD);
        MockHttpSession other = client.loginSession(email, PASSWORD);
        String idBefore = current.getId();

        MvcResult result = mockMvc.perform(post("/api/auth/me/password")
                .session(current)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "currentPassword": "%s", "newPassword": "%s" }
                    """.formatted(PASSWORD, NEW_PASSWORD)))
            .andExpect(status().isNoContent())
            .andReturn();

        MockHttpSession renewed = AccountTestClient.sessionOf(result);
        assertThat(renewed.getId()).as("new session id").isNotEqualTo(idBefore);
        client.me(renewed).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));

        client.me(other)
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.title").value("Authentication required"));
        assertThat(other.isInvalid()).isTrue();

        client.login(email, PASSWORD, AccountTestClient.uniqueIp()).andExpect(status().isUnauthorized());
        client.login(email, NEW_PASSWORD, AccountTestClient.uniqueIp()).andExpect(status().isOk());
    }

    @Test
    void shouldCloseTheSessionOfADeactivatedUser() throws Exception {
        MockHttpSession session = client.loginSession(email, PASSWORD);
        client.me(session).andExpect(status().isOk());

        User user = userRepository.findByEmail(new Email(email)).orElseThrow();
        user.deactivate(Instant.now());
        userRepository.save(user);

        client.me(session).andExpect(status().isUnauthorized());
    }

    @Test
    void shouldNotKeepThePasswordHashInTheSession() throws Exception {
        MockHttpSession session = client.loginSession(email, PASSWORD);

        SecurityContext context = (SecurityContext) session.getAttribute(
            HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        AuthenticatedUser principal = (AuthenticatedUser) context.getAuthentication().getPrincipal();

        assertThat(principal.getPassword()).isNull();
        assertThat(principal.getCredentialsFingerprint()).isNotBlank();
    }
}
