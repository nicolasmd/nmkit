package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import static com.aiplatform.middleware.support.AccountTestClient.PASSWORD;
import static com.aiplatform.middleware.support.AccountTestClient.uniqueEmail;
import static com.aiplatform.middleware.support.AccountTestClient.uniqueIp;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Comparator;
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
 * Email change: request (password required) → link sent to the new address
 * (Mailpit) → POST /api/auth/email/confirm → notice to the previous address,
 * sessions closed, login with the new address.
 */
@SpringBootTest(properties = "app.frontend-url=https://app.example.com")
@AutoConfigureMockMvc
@Testcontainers
class EmailChangeIntegrationTest {

    private static final Pattern LINK = Pattern.compile(
        Pattern.quote("https://app.example.com/confirm-email-change?token=") + "([A-Za-z0-9_-]+)"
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
    private MockHttpSession session;

    @BeforeEach
    void setUp() throws Exception {
        client = new AccountTestClient(mockMvc);
        mailbox = new MailpitClient(mailpit);
        email = uniqueEmail();
        client.register(email);
        session = client.loginSession(email, PASSWORD);
    }

    // ---------- Full flow ----------

    @Test
    void shouldChangeTheEmailWithTheLinkReceivedAtTheNewAddress() throws Exception {
        String newEmail = uniqueEmail();
        MockHttpSession otherSession = client.loginSession(email, PASSWORD);

        requestChange(session, newEmail, PASSWORD).andExpect(status().isAccepted());

        // Nothing changes until the link is used
        client.me(session).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));

        dispatchAll();
        String token = mailbox.extract(newEmail, "Confirmez votre nouvelle adresse email", LINK);

        confirm(token).andExpect(status().isNoContent());

        // Every session is closed; login with the new address only
        client.me(session).andExpect(status().isUnauthorized());
        client.me(otherSession).andExpect(status().isUnauthorized());
        client.login(email, PASSWORD, uniqueIp()).andExpect(status().isUnauthorized());
        MockHttpSession newSession = client.loginSession(newEmail, PASSWORD);
        client.me(newSession)
            .andExpect(jsonPath("$.email").value(newEmail))
            .andExpect(jsonPath("$.emailVerified").value(true));

        // Notice to the previous address, with the new one masked
        dispatchAll();
        String notice = mailbox.text(email, "L'adresse email de votre compte a été modifiée");
        assertThat(notice).contains(newEmail.charAt(0) + "***@example.com").doesNotContain(newEmail);
    }

    // ---------- Request rules ----------

    @Test
    void shouldRejectAWrongCurrentPassword() throws Exception {
        requestChange(session, uniqueEmail(), "WrongPassword123")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid current password"));
    }

    @Test
    void shouldRejectAnAddressAlreadyUsed() throws Exception {
        String taken = uniqueEmail();
        client.register(taken);

        requestChange(session, taken, PASSWORD)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Email already used"));
    }

    @Test
    void shouldRejectTheCurrentAddress() throws Exception {
        requestChange(session, email.toUpperCase(), PASSWORD)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Email unchanged"));
    }

    @Test
    void shouldLimitRequestsToOnePerMinute() throws Exception {
        requestChange(session, uniqueEmail(), PASSWORD).andExpect(status().isAccepted());

        requestChange(session, uniqueEmail(), PASSWORD)
            .andExpect(status().isTooManyRequests())
            .andExpect(header().exists("Retry-After"))
            .andExpect(jsonPath("$.title").value("Too many requests"));
    }

    @Test
    void shouldRequireAuthenticationToRequestAChange() throws Exception {
        mockMvc.perform(post("/api/auth/me/email")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(changeBody(uniqueEmail(), PASSWORD)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAnInvalidNewAddress() throws Exception {
        requestChange(session, "not-an-email", PASSWORD)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("newEmail"));
    }

    // ---------- Link rules ----------

    @Test
    void shouldAcceptOnlyTheLatestRequest() throws Exception {
        String first = uniqueEmail();
        requestChange(session, first, PASSWORD).andExpect(status().isAccepted());
        String firstToken = latestOutboxToken(first);
        jdbcTemplate.update("UPDATE email_change_requests SET created_at = created_at - interval '2 minutes'");

        String second = uniqueEmail();
        requestChange(session, second, PASSWORD).andExpect(status().isAccepted());

        confirm(firstToken)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid email change token"));
        confirm(latestOutboxToken(second)).andExpect(status().isNoContent());
        client.loginSession(second, PASSWORD);
    }

    @Test
    void shouldRejectAnExpiredLink() throws Exception {
        String newEmail = uniqueEmail();
        requestChange(session, newEmail, PASSWORD).andExpect(status().isAccepted());
        jdbcTemplate.update(
            "UPDATE email_change_requests SET created_at = created_at - interval '25 hours', "
                + "expires_at = expires_at - interval '25 hours' WHERE new_email = ?", newEmail);

        confirm(latestOutboxToken(newEmail))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Email change token expired"));
        client.me(session).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void shouldRejectAReusedLink() throws Exception {
        String newEmail = uniqueEmail();
        requestChange(session, newEmail, PASSWORD).andExpect(status().isAccepted());
        String token = latestOutboxToken(newEmail);
        confirm(token).andExpect(status().isNoContent());

        confirm(token)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid email change token"));
    }

    @Test
    void shouldRejectTheLinkWhenAnotherAccountTookTheAddressInTheMeantime() throws Exception {
        String newEmail = uniqueEmail();
        requestChange(session, newEmail, PASSWORD).andExpect(status().isAccepted());
        String token = latestOutboxToken(newEmail);
        client.register(newEmail);

        confirm(token)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Email already used"));
        client.me(session).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
    }

    @Test
    void shouldRequireCsrfToConfirm() throws Exception {
        mockMvc.perform(post("/api/auth/email/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "token": "abc" }
                    """))
            .andExpect(status().isForbidden());
    }

    // ---------- Helpers ----------

    private ResultActions requestChange(MockHttpSession authenticated, String newEmail, String password)
            throws Exception {
        return mockMvc.perform(post("/api/auth/me/email")
            .session(authenticated)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(changeBody(newEmail, password)));
    }

    private static String changeBody(String newEmail, String password) {
        return """
            { "newEmail": "%s", "currentPassword": "%s" }
            """.formatted(newEmail, password);
    }

    private ResultActions confirm(String token) throws Exception {
        return mockMvc.perform(post("/api/auth/email/confirm")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "token": "%s" }
                """.formatted(token)));
    }

    private void dispatchAll() {
        // Batches of 20: earlier tests of the class may have left emails in the outbox
        while (dispatcher.dispatchPending() > 0) {
            // keep dispatching
        }
    }

    /** Raw token of the latest confirmation queued for this new address (not sent yet). */
    private String latestOutboxToken(String newEmail) {
        return outboxRepository.findAll().stream()
            .filter(row -> row.getRecipient().equals(newEmail))
            .filter(row -> row.getTemplate().equals(EmailTemplate.EMAIL_CHANGE_CONFIRMATION.name()))
            .max(Comparator.comparing(EmailOutboxJpaEntity::getCreatedAt))
            .orElseThrow()
            .getParams().get("token");
    }
}
