package com.aiplatform.middleware.infrastructure.adapter.in.scheduler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.application.port.in.onboarding.send.SendOnboardingEmailsUseCase;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailCommand;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailResult;
import com.aiplatform.middleware.application.port.in.onboarding.sendone.SendOnboardingEmailUseCase;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.onboarding.OnboardingEmailId;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxDispatcher;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;
import com.aiplatform.middleware.support.TestUsers;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Onboarding sequence against PostgreSQL and Mailpit, with the emails taken
 * over by the V10 migration (J+1, J+3, J+7 and their audience variants):
 * selection by calendar day, idempotence (sequential and concurrent),
 * audiences, the List-Unsubscribe headers and the one-click unsubscribe,
 * email preferences.
 *
 * <p>The database is shared by the tests of the class and the daily run
 * handles every due user: assertions target each test's own users only.
 */
@SpringBootTest(properties = {
    "app.frontend-url=https://app.example.com",
    "app.public-api-url=https://api.example.com"
})
@AutoConfigureMockMvc
@Testcontainers
class OnboardingEmailIntegrationTest {

    private static final String PASSWORD = "MySecurePassword123";

    // Emails taken over by V10__configurable_onboarding.sql
    private static final String DAY_1_WITHOUT_ORGANIZATION = "7d3e0b52-1a01-4c00-9a00-000000000101";
    private static final String DAY_1_WITH_ORGANIZATION = "7d3e0b52-1a01-4c00-9a00-000000000102";
    private static final String DAY_3_WITHOUT_ORGANIZATION = "7d3e0b52-1a01-4c00-9a00-000000000301";
    private static final String DAY_3_ORGANIZATION_WITHOUT_TEAM = "7d3e0b52-1a01-4c00-9a00-000000000302";
    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final int MAILPIT_SMTP_PORT = 1025;
    private static final int MAILPIT_HTTP_PORT = 8025;
    private static final Pattern ONE_CLICK_URL = Pattern.compile(
        "<" + Pattern.quote("https://api.example.com/api/public/email/unsubscribe?token=") + "([^>]+)>"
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
    private SendOnboardingEmailsUseCase sendOnboardingEmails;

    @Autowired
    private SendOnboardingEmailUseCase sendOnboardingEmail;

    @Autowired
    private CreateUserUseCase createUserUseCase;

    @Autowired
    private CreateOrganizationUseCase createOrganizationUseCase;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserCredentialRepository userCredentialRepository;

    @Autowired
    private OrganizationMembershipRepository membershipRepository;

    @Autowired
    private EmailOutboxDispatcher dispatcher;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ---------- Selection ----------

    @Test
    void shouldQueueDay1ForVerifiedUserCreatedYesterdayOnlyOnce() {
        String email = uniqueEmail();
        UserId userId = verifiedUserCreatedDaysAgo(email, 1);

        sendOnboardingEmails.execute();
        sendOnboardingEmails.execute();

        // The variant for users without organization; the other one does not apply
        assertThat(onboardingSubjectsFor(email)).containsExactly("Bienvenue sur AI Platform : vos premiers pas");
        assertThat(journal(userId)).containsExactlyInAnyOrder(
            DAY_1_WITHOUT_ORGANIZATION + ":SENT",
            DAY_1_WITH_ORGANIZATION + ":SKIPPED");
        assertThat(onboardingBodiesFor(email)).singleElement().asString()
            .contains("Créer mon organisation")
            .doesNotContain("Accéder à mon espace");
    }

    @Test
    void shouldNotQueueAnythingOnTheDayOfSignup() {
        String email = uniqueEmail();
        verifiedUserCreatedDaysAgo(email, 0);

        sendOnboardingEmails.execute();

        assertThat(onboardingSubjectsFor(email)).isEmpty();
    }

    @Test
    void shouldIgnoreUnverifiedAndUnsubscribedUsers() {
        String unverified = uniqueEmail();
        UserId unverifiedId = createUser(unverified);
        backdate(unverifiedId, 1);

        String unsubscribed = uniqueEmail();
        UserId unsubscribedId = verifiedUserCreatedDaysAgo(unsubscribed, 1);
        User user = userRepository.findById(unsubscribedId).orElseThrow();
        user.unsubscribeFromMarketingEmails(Instant.now());
        userRepository.save(user);

        sendOnboardingEmails.execute();

        assertThat(onboardingSubjectsFor(unverified)).isEmpty();
        assertThat(onboardingSubjectsFor(unsubscribed)).isEmpty();
        assertThat(journal(unverifiedId)).isEmpty();
        assertThat(journal(unsubscribedId)).isEmpty();
    }

    @Test
    void shouldSkipOutdatedStepsAndDay3WhenTheTeamIsAlreadyThere() {
        String email = uniqueEmail();
        UserId userId = verifiedUserCreatedDaysAgo(email, 3);
        UUID organizationId = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Acme", userId))
            .id();
        UserId colleague = createUser(uniqueEmail());
        membershipRepository.save(OrganizationMembership.create(
            OrganizationId.from(organizationId), colleague, OrganizationRole.MEMBER, Instant.now()
        ));

        sendOnboardingEmails.execute();

        // Day 1 is outdated (day 3 is due): never sent. No day-3 variant applies.
        assertThat(onboardingSubjectsFor(email)).isEmpty();
        assertThat(journal(userId)).containsExactlyInAnyOrder(
            DAY_3_WITHOUT_ORGANIZATION + ":SKIPPED",
            DAY_3_ORGANIZATION_WITHOUT_TEAM + ":SKIPPED");
    }

    @Test
    void shouldQueueOneEmailWhenTwoInstancesRunConcurrently() throws Exception {
        String email = uniqueEmail();
        UserId userId = verifiedUserCreatedDaysAgo(email, 1);
        SendOnboardingEmailCommand command = new SendOnboardingEmailCommand(
            userId, OnboardingEmailId.from(UUID.fromString(DAY_1_WITHOUT_ORGANIZATION)));

        CountDownLatch start = new CountDownLatch(1);
        Callable<SendOnboardingEmailResult> task = () -> {
            start.await(10, TimeUnit.SECONDS);
            return sendOnboardingEmail.execute(command);
        };
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<SendOnboardingEmailResult> first = executor.submit(task);
            Future<SendOnboardingEmailResult> second = executor.submit(task);
            start.countDown();

            assertThat(List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)))
                .containsExactlyInAnyOrder(SendOnboardingEmailResult.SENT, SendOnboardingEmailResult.ALREADY_HANDLED);
        } finally {
            executor.shutdownNow();
        }

        assertThat(onboardingSubjectsFor(email)).hasSize(1);
    }

    // ---------- Delivery and one-click unsubscribe ----------

    @Test
    void shouldSendWithListUnsubscribeHeadersThatUnsubscribeInOneClick() throws Exception {
        String email = uniqueEmail();
        UserId userId = verifiedUserCreatedDaysAgo(email, 1);
        AuthenticatedUser principal = principal(userId, email);

        sendOnboardingEmails.execute();
        while (dispatcher.dispatchPending() > 0) {
            // drain the outbox (signup verification emails of every test included)
        }

        JsonNode message = mailpitMessageTo(email, "Bienvenue sur AI Platform : vos premiers pas");
        String id = message.path("ID").asString();
        JsonNode headers = mailpitGet("/api/v1/message/" + id + "/headers");
        assertThat(headers.path("List-Unsubscribe-Post").get(0).asString())
            .isEqualTo("List-Unsubscribe=One-Click");
        Matcher matcher = ONE_CLICK_URL.matcher(headers.path("List-Unsubscribe").get(0).asString());
        assertThat(matcher.matches()).isTrue();
        String token = URLDecoder.decode(matcher.group(1), StandardCharsets.UTF_8);
        assertThat(message.path("HTML").asString())
            .contains("https://app.example.com/unsubscribe?token=");

        // What a mail client does (RFC 8058): no session, no CSRF token
        mockMvc.perform(post("/api/public/email/unsubscribe")
                .param("token", token)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .content("List-Unsubscribe=One-Click"))
            .andExpect(status().isNoContent());

        assertThat(userRepository.findById(userId).orElseThrow().acceptsMarketingEmails()).isFalse();
        mockMvc.perform(get("/api/auth/me").with(user(principal)))
            .andExpect(jsonPath("$.marketingEmails").value(false));

        // Idempotent
        mockMvc.perform(post("/api/public/email/unsubscribe").param("token", token))
            .andExpect(status().isNoContent());
    }

    @Test
    void shouldRejectForgedUnsubscribeToken() throws Exception {
        mockMvc.perform(post("/api/public/email/unsubscribe").param("token", "forged.token"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid unsubscribe link"));
    }

    @Test
    void shouldRejectUnsubscribeWithoutToken() throws Exception {
        mockMvc.perform(post("/api/public/email/unsubscribe"))
            .andExpect(status().isBadRequest());
    }

    // ---------- Email preferences ----------

    @Test
    void shouldOptOutAndBackInFromEmailPreferences() throws Exception {
        String email = uniqueEmail();
        AuthenticatedUser principal = principal(createUser(email), email);

        mockMvc.perform(get("/api/auth/me").with(user(principal)))
            .andExpect(jsonPath("$.marketingEmails").value(true));

        updatePreferences(principal, false);
        mockMvc.perform(get("/api/auth/me").with(user(principal)))
            .andExpect(jsonPath("$.marketingEmails").value(false));

        updatePreferences(principal, true);
        mockMvc.perform(get("/api/auth/me").with(user(principal)))
            .andExpect(jsonPath("$.marketingEmails").value(true));
    }

    @Test
    void shouldProtectEmailPreferences() throws Exception {
        String email = uniqueEmail();
        AuthenticatedUser principal = principal(createUser(email), email);
        String body = """
            { "marketingEmails": false }
            """;

        mockMvc.perform(put("/api/auth/me/email-preferences")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/auth/me/email-preferences")
                .with(user(principal))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/auth/me/email-preferences")
                .with(user(principal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("marketingEmails"));
    }

    // ---------- Helpers ----------

    private void updatePreferences(AuthenticatedUser principal, boolean marketingEmails) throws Exception {
        mockMvc.perform(put("/api/auth/me/email-preferences")
                .with(user(principal))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "marketingEmails": %s }
                    """.formatted(marketingEmails)))
            .andExpect(status().isNoContent());
    }

    private UserId createUser(String email) {
        return UserId.from(createUserUseCase
            .execute(new CreateUserCommand(email, "John", "Doe", PASSWORD))
            .id());
    }

    private UserId verifiedUserCreatedDaysAgo(String email, int days) {
        UserId userId = createUser(email);
        TestUsers.markEmailVerified(userRepository, userId);
        backdate(userId, days);
        return userId;
    }

    /** Noon (Paris) of the calendar day {@code days} days ago: unambiguous for the daily selection. */
    private void backdate(UserId userId, int days) {
        Instant createdAt = LocalDate.now(PARIS).minusDays(days).atTime(12, 0).atZone(PARIS).toInstant();
        jdbcTemplate.update(
            "UPDATE users SET created_at = ? WHERE id = ?",
            Timestamp.from(createdAt), userId.value()
        );
    }

    private AuthenticatedUser principal(UserId userId, String email) {
        String hash = userCredentialRepository.findPasswordHashByUserId(userId).orElseThrow();
        return new AuthenticatedUser(userId, new Email(email), hash, true);
    }

    private List<String> onboardingSubjectsFor(String email) {
        return onboardingParamsFor(email, "subject");
    }

    private List<String> onboardingBodiesFor(String email) {
        return onboardingParamsFor(email, "bodyHtml");
    }

    /** One param of the onboarding emails queued for this address (params are emptied once sent). */
    private List<String> onboardingParamsFor(String email, String param) {
        return jdbcTemplate.queryForList(
            "SELECT params ->> ? FROM email_outbox WHERE recipient = ? AND template = 'ONBOARDING' ORDER BY created_at",
            String.class,
            param, email
        );
    }

    private List<String> journal(UserId userId) {
        return jdbcTemplate.queryForList(
            "SELECT onboarding_email_id || ':' || outcome FROM onboarding_email_log WHERE user_id = ?",
            String.class,
            userId.value()
        );
    }

    private static String uniqueEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    private JsonNode mailpitMessageTo(String recipient, String subject) throws Exception {
        String query = URLEncoder.encode(
            "to:\"" + recipient + "\" subject:\"" + subject + "\"", StandardCharsets.UTF_8
        );
        JsonNode search = mailpitGet("/api/v1/search?query=" + query);
        assertThat(search.path("messages").size()).isEqualTo(1);
        return mailpitGet("/api/v1/message/" + search.path("messages").get(0).path("ID").asString());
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
