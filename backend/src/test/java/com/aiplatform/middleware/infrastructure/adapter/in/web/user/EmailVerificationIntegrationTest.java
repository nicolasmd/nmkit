package com.aiplatform.middleware.infrastructure.adapter.in.web.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxDispatcher;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxJpaEntity;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxStatus;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Email verification from signup to the verified account:
 * register → outbox → SMTP (Mailpit) → link → POST /api/auth/verify-email,
 * plus the access rule (403 until verified) and the resend endpoint.
 */
@SpringBootTest(properties = "app.frontend-url=https://app.example.com")
@AutoConfigureMockMvc
@Testcontainers
class EmailVerificationIntegrationTest {

    private static final String PASSWORD = "MySecurePassword123";
    private static final int MAILPIT_SMTP_PORT = 1025;
    private static final int MAILPIT_HTTP_PORT = 8025;
    private static final Pattern LINK = Pattern.compile(
        Pattern.quote("https://app.example.com/verify-email?token=") + "([A-Za-z0-9_-]+)"
    );

    @Container
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17");

    @Container
    static GenericContainer<?> mailpit = new GenericContainer<>("axllent/mailpit:v1.33.1")
        .withExposedPorts(MAILPIT_SMTP_PORT, MAILPIT_HTTP_PORT)
        .waitingFor(Wait.forHttp("/livez").forPort(MAILPIT_HTTP_PORT));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.mail.host", mailpit::getHost);
        registry.add("spring.mail.port", () -> mailpit.getMappedPort(MAILPIT_SMTP_PORT));
    }

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmailOutboxDispatcher dispatcher;

    @Autowired
    private EmailOutboxJpaRepository outboxRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserCredentialRepository userCredentialRepository;

    @Autowired
    private OrganizationMembershipRepository membershipRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ---------- Full flow ----------

    @Test
    void shouldVerifyEmailWithLinkReceivedBySmtp() throws Exception {
        String email = uniqueEmail();
        AuthenticatedUser principal = register(email);

        getMe(principal).andExpect(jsonPath("$.emailVerified").value(false));
        assertThat(outboxRowsFor(email)).singleElement()
            .extracting(EmailOutboxJpaEntity::getStatus).isEqualTo(EmailOutboxStatus.PENDING);

        dispatcher.dispatchPending();

        String token = tokenFromMailpit(email);
        verifyEmail(token).andExpect(status().isNoContent());

        getMe(principal).andExpect(jsonPath("$.emailVerified").value(true));
        assertThat(userRepository.findById(principal.getUserId()).orElseThrow().isEmailVerified()).isTrue();

        // The restricted action is now allowed
        createOrganization(principal).andExpect(status().isCreated());
    }

    // ---------- Access rule ----------

    @Test
    void shouldRefuseOrganizationCreationUntilEmailIsVerified() throws Exception {
        AuthenticatedUser principal = register(uniqueEmail());

        createOrganization(principal)
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Email not verified"));

        assertThat(membershipRepository.findByUserId(principal.getUserId())).isEmpty();
    }

    @Test
    void shouldLetUnverifiedUserReadAndUpdateTheirProfile() throws Exception {
        AuthenticatedUser principal = register(uniqueEmail());

        getMe(principal).andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/me/password")
                .with(user(principal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "currentPassword": "%s", "newPassword": "AnotherPassword456" }
                    """.formatted(PASSWORD)))
            .andExpect(status().isNoContent());
    }

    // ---------- POST /api/auth/verify-email ----------

    @Test
    void shouldAcceptSameLinkTwice() throws Exception {
        String email = uniqueEmail();
        register(email);
        String token = latestOutboxToken(email);

        verifyEmail(token).andExpect(status().isNoContent());
        verifyEmail(token).andExpect(status().isNoContent());
    }

    @Test
    void shouldRejectUnknownToken() throws Exception {
        verifyEmail("not-a-real-token")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid verification token"));
    }

    @Test
    void shouldRejectBlankToken() throws Exception {
        verifyEmail(" ")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("token"));
    }

    @Test
    void shouldRejectExpiredTokenAndKeepEmailUnverified() throws Exception {
        String email = uniqueEmail();
        AuthenticatedUser principal = register(email);
        String token = latestOutboxToken(email);
        jdbcTemplate.update(
            // Link sent 25 hours ago
            "UPDATE email_verification_tokens SET created_at = created_at - interval '25 hours', "
                + "expires_at = expires_at - interval '25 hours' WHERE user_id = ?",
            principal.getUserId().value()
        );

        verifyEmail(token)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Verification token expired"));

        assertThat(userRepository.findById(principal.getUserId()).orElseThrow().isEmailVerified()).isFalse();
    }

    @Test
    void shouldRejectVerificationWithoutCsrfToken() throws Exception {
        String email = uniqueEmail();
        AuthenticatedUser principal = register(email);

        mockMvc.perform(post("/api/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(tokenBody(latestOutboxToken(email))))
            .andExpect(status().isForbidden());

        assertThat(userRepository.findById(principal.getUserId()).orElseThrow().isEmailVerified()).isFalse();
    }

    // ---------- POST /api/auth/me/verify-email/resend ----------

    @Test
    void shouldRateLimitResendRightAfterSignup() throws Exception {
        String email = uniqueEmail();
        AuthenticatedUser principal = register(email);

        resend(principal)
            .andExpect(status().isTooManyRequests())
            .andExpect(header().exists("Retry-After"))
            .andExpect(jsonPath("$.title").value("Too many requests"));

        assertThat(outboxRowsFor(email)).hasSize(1);
    }

    @Test
    void shouldResendNewLinkAndInvalidatePreviousOne() throws Exception {
        String email = uniqueEmail();
        AuthenticatedUser principal = register(email);
        String firstToken = latestOutboxToken(email);
        makeTokensOlderThanResendInterval(principal.getUserId());

        resend(principal).andExpect(status().isAccepted());

        assertThat(outboxRowsFor(email)).hasSize(2);
        String secondToken = latestOutboxToken(email);
        assertThat(secondToken).isNotEqualTo(firstToken);

        verifyEmail(firstToken)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid verification token"));
        verifyEmail(secondToken).andExpect(status().isNoContent());
    }

    @Test
    void shouldRefuseResendWhenEmailIsAlreadyVerified() throws Exception {
        String email = uniqueEmail();
        AuthenticatedUser principal = register(email);
        verifyEmail(latestOutboxToken(email)).andExpect(status().isNoContent());

        resend(principal)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Email already verified"));
    }

    @Test
    void shouldRequireAuthenticationToResend() throws Exception {
        mockMvc.perform(post("/api/auth/me/verify-email/resend").with(csrf()))
            .andExpect(status().isUnauthorized());
    }

    // ---------- Helpers ----------

    private AuthenticatedUser register(String email) throws Exception {
        String body = mockMvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "email": "%s", "firstName": "John", "lastName": "Doe", "password": "%s" }
                    """.formatted(email, PASSWORD)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        UserId userId = UserId.from(UUID.fromString(jsonMapper.readTree(body).path("id").asString()));
        String hash = userCredentialRepository.findPasswordHashByUserId(userId).orElseThrow();
        return new AuthenticatedUser(userId, new Email(email), hash, true);
    }

    private ResultActions getMe(AuthenticatedUser principal) throws Exception {
        return mockMvc.perform(get("/api/auth/me").with(user(principal)));
    }

    private ResultActions verifyEmail(String token) throws Exception {
        return mockMvc.perform(post("/api/auth/verify-email")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(tokenBody(token)));
    }

    private ResultActions resend(AuthenticatedUser principal) throws Exception {
        return mockMvc.perform(post("/api/auth/me/verify-email/resend")
            .with(user(principal))
            .with(csrf()));
    }

    private ResultActions createOrganization(AuthenticatedUser principal) throws Exception {
        return mockMvc.perform(post("/api/organizations")
            .with(user(principal))
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                { "name": "Acme" }
                """));
    }

    private static String tokenBody(String token) {
        return """
            { "token": "%s" }
            """.formatted(token);
    }

    private static String uniqueEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    private List<EmailOutboxJpaEntity> outboxRowsFor(String email) {
        return outboxRepository.findAll().stream()
            .filter(row -> row.getRecipient().equals(email))
            .sorted(Comparator.comparing(EmailOutboxJpaEntity::getCreatedAt))
            .toList();
    }

    /** Raw token of the latest email queued for this address (not sent yet, so params are still there). */
    private String latestOutboxToken(String email) {
        return outboxRowsFor(email).getLast().getParams().get("token");
    }

    private void makeTokensOlderThanResendInterval(UserId userId) {
        jdbcTemplate.update(
            "UPDATE email_verification_tokens SET created_at = created_at - interval '2 minutes' WHERE user_id = ?",
            userId.value()
        );
    }

    private String tokenFromMailpit(String email) throws Exception {
        String query = URLEncoder.encode("to:\"" + email + "\"", StandardCharsets.UTF_8);
        JsonNode search = mailpitGet("/api/v1/search?query=" + query);
        assertThat(search.path("messages").size()).isEqualTo(1);

        JsonNode message = mailpitGet("/api/v1/message/" + search.path("messages").get(0).path("ID").asString());
        Matcher matcher = LINK.matcher(message.path("Text").asString());
        assertThat(matcher.find()).as("verification link in the email").isTrue();
        return matcher.group(1);
    }

    private JsonNode mailpitGet(String path) throws Exception {
        URI uri = URI.create("http://" + mailpit.getHost() + ":" + mailpit.getMappedPort(MAILPIT_HTTP_PORT) + path);
        HttpResponse<String> response = httpClient.send(
            HttpRequest.newBuilder(uri).GET().build(),
            HttpResponse.BodyHandlers.ofString()
        );
        assertThat(response.statusCode()).isEqualTo(200);
        return jsonMapper.readTree(response.body());
    }
}
