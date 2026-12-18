package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import static com.aiplatform.middleware.support.AccountTestClient.PASSWORD;
import static com.aiplatform.middleware.support.AccountTestClient.uniqueEmail;
import static com.aiplatform.middleware.support.AccountTestClient.uniqueIp;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.application.port.out.email.EmailTemplate;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxDispatcher;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxJpaEntity;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxJpaRepository;
import com.aiplatform.middleware.support.AccountTestClient;
import com.aiplatform.middleware.support.MailpitClient;

/**
 * Forgotten password: request → outbox → SMTP (Mailpit) → link →
 * POST /api/auth/password/reset, and its effects (sessions, verification,
 * login lock, security notice).
 */
@SpringBootTest(properties = "app.frontend-url=https://app.example.com")
@AutoConfigureMockMvc
@Testcontainers
class PasswordResetIntegrationTest {

    private static final String NEW_PASSWORD = "MyNewSecurePassword456";
    private static final Pattern LINK = Pattern.compile(
        Pattern.quote("https://app.example.com/reset-password?token=") + "([A-Za-z0-9_-]+)"
    );

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Container
    static GenericContainer<?> mailpit = new GenericContainer<>("axllent/mailpit:v1.33.1")
        .withExposedPorts(MailpitClient.SMTP_PORT, MailpitClient.HTTP_PORT)
        .waitingFor(Wait.forHttp("/livez").forPort(MailpitClient.HTTP_PORT));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.mail.host", mailpit::getHost);
        registry.add("spring.mail.port", () -> mailpit.getMappedPort(MailpitClient.SMTP_PORT));
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmailOutboxDispatcher dispatcher;

    @Autowired
    private EmailOutboxJpaRepository outboxRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private AccountTestClient client;
    private MailpitClient mailbox;
    private String email;

    @BeforeEach
    void setUp() throws Exception {
        client = new AccountTestClient(mockMvc);
        mailbox = new MailpitClient(mailpit);
        email = uniqueEmail();
        client.register(email);
    }

    // ---------- Full flow ----------

    @Test
    void shouldResetThePasswordWithTheLinkReceivedBySmtp() throws Exception {
        MockHttpSession oldSession = client.loginSession(email, PASSWORD);
        client.me(oldSession).andExpect(jsonPath("$.emailVerified").value(false));

        forgot(email).andExpect(status().isAccepted());
        dispatchAll();
        String token = mailbox.extract(email, "Réinitialisez votre mot de passe", LINK);

        reset(token, NEW_PASSWORD).andExpect(status().isNoContent());

        // Every session is closed, no automatic login
        client.me(oldSession).andExpect(status().isUnauthorized());
        client.login(email, PASSWORD, uniqueIp()).andExpect(status().isUnauthorized());
        MockHttpSession newSession = client.loginSession(email, NEW_PASSWORD);

        // The link proved the address
        client.me(newSession).andExpect(jsonPath("$.emailVerified").value(true));

        dispatchAll();
        assertThat(mailbox.text(email, "Votre mot de passe a été modifié"))
            .contains("Le mot de passe de votre compte AI Platform vient d'être modifié");
    }

    @Test
    void shouldLiftTheLoginLockOfTheEmail() throws Exception {
        for (int i = 0; i < 5; i++) {
            client.login(email, "WrongPassword123", uniqueIp()).andExpect(status().isUnauthorized());
        }
        client.login(email, PASSWORD, uniqueIp()).andExpect(status().isTooManyRequests());

        forgot(email).andExpect(status().isAccepted());
        reset(latestOutboxToken(email, EmailTemplate.PASSWORD_RESET), NEW_PASSWORD)
            .andExpect(status().isNoContent());

        client.login(email, NEW_PASSWORD, uniqueIp()).andExpect(status().isOk());
    }

    // ---------- No account enumeration ----------

    @Test
    void shouldAnswerTheSameWayForAnUnknownEmail() throws Exception {
        String unknown = uniqueEmail();

        forgot(unknown).andExpect(status().isAccepted());

        assertThat(outboxRowsFor(unknown)).isEmpty();
    }

    @Test
    void shouldSilentlyIgnoreASecondRequestWithinAMinute() throws Exception {
        forgot(email).andExpect(status().isAccepted());
        forgot(email).andExpect(status().isAccepted());

        assertThat(outboxRowsFor(email).stream()
            .filter(row -> row.getTemplate().equals(EmailTemplate.PASSWORD_RESET.name()))).hasSize(1);
    }

    // ---------- Link rules ----------

    @Test
    void shouldRejectAReusedToken() throws Exception {
        forgot(email).andExpect(status().isAccepted());
        String token = latestOutboxToken(email, EmailTemplate.PASSWORD_RESET);
        reset(token, NEW_PASSWORD).andExpect(status().isNoContent());

        reset(token, "AnotherPassword789")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid password reset token"));
    }

    @Test
    void shouldRejectAnExpiredToken() throws Exception {
        forgot(email).andExpect(status().isAccepted());
        String token = latestOutboxToken(email, EmailTemplate.PASSWORD_RESET);
        jdbcTemplate.update(
            "UPDATE password_reset_tokens SET created_at = created_at - interval '2 hours', "
                + "expires_at = expires_at - interval '2 hours'");

        reset(token, NEW_PASSWORD)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Password reset token expired"));
        client.login(email, PASSWORD, uniqueIp()).andExpect(status().isOk());
    }

    @Test
    void shouldRejectAnUnknownToken() throws Exception {
        reset("unknown-token", NEW_PASSWORD)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid password reset token"));
    }

    @Test
    void shouldRejectATooShortPassword() throws Exception {
        forgot(email).andExpect(status().isAccepted());

        reset(latestOutboxToken(email, EmailTemplate.PASSWORD_RESET), "short")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("newPassword"));
    }

    @Test
    void shouldRequireCsrfOnPublicEndpoints() throws Exception {
        mockMvc.perform(post("/api/auth/password/forgot")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "email": "%s" }
                    """.formatted(email)))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/password/reset")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "token": "abc", "newPassword": "%s" }
                    """.formatted(NEW_PASSWORD)))
            .andExpect(status().isForbidden());
    }

    // ---------- Helpers ----------

    private ResultActions forgot(String address) throws Exception {
        return mockMvc.perform(post("/api/auth/password/forgot")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "email": "%s" }
                """.formatted(address)));
    }

    private ResultActions reset(String token, String newPassword) throws Exception {
        return mockMvc.perform(post("/api/auth/password/reset")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "token": "%s", "newPassword": "%s" }
                """.formatted(token, newPassword)));
    }

    private void dispatchAll() {
        // Batches of 20: earlier tests of the class may have left emails in the outbox
        while (dispatcher.dispatchPending() > 0) {
            // keep dispatching
        }
    }

    private List<EmailOutboxJpaEntity> outboxRowsFor(String address) {
        return outboxRepository.findAll().stream()
            .filter(row -> row.getRecipient().equals(address))
            .sorted(Comparator.comparing(EmailOutboxJpaEntity::getCreatedAt))
            .toList();
    }

    /** Raw token of the latest email of this template queued for the address (not sent yet). */
    private String latestOutboxToken(String address, EmailTemplate template) {
        return outboxRowsFor(address).stream()
            .filter(row -> row.getTemplate().equals(template.name()))
            .reduce((first, second) -> second)
            .orElseThrow()
            .getParams().get("token");
    }
}
