package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminCommand;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminUseCase;
import com.aiplatform.middleware.application.port.in.onboarding.send.SendOnboardingEmailsUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxDispatcher;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;
import com.aiplatform.middleware.support.MailpitClient;
import com.aiplatform.middleware.support.TestUsers;

import tools.jackson.databind.json.JsonMapper;

/**
 * /api/admin/onboarding-emails against PostgreSQL and Mailpit: access rules,
 * cleaning of the administrator's HTML, test email, and the effect of the
 * status on the daily run (activation, edit without resending, archive).
 *
 * <p>Each test writes emails with a unique subject and checks its own users
 * only: the database and the daily run are shared by the tests of the class.
 */
@SpringBootTest(properties = {
    "app.frontend-url=https://app.example.com",
    "app.public-api-url=https://api.example.com"
})
@AutoConfigureMockMvc
@Testcontainers
class AdminOnboardingEmailIntegrationTest {

    private static final String BASE = "/api/admin/onboarding-emails";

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

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private MailpitClient mailpitClient;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CreateUserUseCase createUserUseCase;

    @Autowired
    private BootstrapPlatformAdminUseCase bootstrapPlatformAdminUseCase;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserCredentialRepository userCredentialRepository;

    @Autowired
    private SendOnboardingEmailsUseCase sendOnboardingEmails;

    @Autowired
    private EmailOutboxDispatcher dispatcher;

    private AuthenticatedUser admin;
    private AuthenticatedUser regularUser;

    @BeforeEach
    void setUp() {
        mailpitClient = new MailpitClient(mailpit);
        admin = newUser("Ada", true);
        regularUser = newUser("John", false);
    }

    // ---------- Access ----------

    @Test
    void shouldReserveTheEndpointsToPlatformAdministrators() throws Exception {
        mockMvc.perform(get(BASE))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(get(BASE).with(user(regularUser)))
            .andExpect(status().isForbidden());
        // Authority in session but not in the database: the session is closed
        mockMvc.perform(post(BASE).with(user(withAdminAuthority(regularUser))).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body(uniqueSubject(), 0, "<p>x</p>")))
            .andExpect(status().isUnauthorized());
        // CSRF required
        mockMvc.perform(post(BASE).with(user(admin))
                .contentType(MediaType.APPLICATION_JSON).content(body(uniqueSubject(), 0, "<p>x</p>")))
            .andExpect(status().isForbidden());
    }

    // ---------- Create, read ----------

    @Test
    void shouldCreateAPausedEmailWithCleanedBody() throws Exception {
        String subject = uniqueSubject();

        String id = create(subject, 0,
            "<p onclick=\\\"x()\\\">Bonjour {{firstName}}</p><script>alert(1)</script>"
                + "<p><a class=\\\"button\\\" href=\\\"{{frontendUrl}}/start\\\">Go</a></p>")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PAUSED"))
            .andExpect(jsonPath("$.delayDays").value(0))
            .andExpect(jsonPath("$.audience").value("ALL"))
            .andExpect(jsonPath("$.bodyHtml").value(
                "<p>Bonjour {{firstName}}</p><p><a class=\"button\" href=\"{{frontendUrl}}/start\">Go</a></p>"))
            .andReturn().getResponse().getContentAsString();

        mockMvc.perform(get(BASE + "/" + idOf(id)).with(user(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.subject").value(subject));
    }

    @Test
    void shouldListTheEmailsTakenOverByTheMigrationByDelay() throws Exception {
        mockMvc.perform(get(BASE).with(user(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[?(@.id == '7d3e0b52-1a01-4c00-9a00-000000000101')].delayDays").value(1))
            .andExpect(jsonPath("$[?(@.id == '7d3e0b52-1a01-4c00-9a00-000000000302')].audience")
                .value("ORGANIZATION_WITHOUT_TEAM"))
            .andExpect(jsonPath("$[?(@.id == '7d3e0b52-1a01-4c00-9a00-000000000701')].status").value("ACTIVE"));
    }

    @Test
    void shouldRejectInvalidContent() throws Exception {
        create(uniqueSubject(), 0, "<p>Bonjour {{prenom}}</p>")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid onboarding email"))
            .andExpect(jsonPath("$.detail").value(
                "Unknown variable(s) in body: {{prenom}}. Allowed: {{firstName}}, {{frontendUrl}}"));

        create(uniqueSubject(), 0, "<script>alert(1)</script>")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Body must not be empty"));

        create(uniqueSubject(), 400, "<p>x</p>")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("delayDays"));

        mockMvc.perform(post(BASE).with(user(admin)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "name": "x", "delayDays": 1, "audience": "NOBODY", "subject": "x", "bodyHtml": "<p>x</p>" }
                    """))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldAnswer404ForUnknownEmail() throws Exception {
        mockMvc.perform(get(BASE + "/" + UUID.randomUUID()).with(user(admin)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Onboarding email not found"));
        mockMvc.perform(post(BASE + "/" + UUID.randomUUID() + "/activate").with(user(admin)).with(csrf()))
            .andExpect(status().isNotFound());
    }

    // ---------- Test email ----------

    @Test
    void shouldSendTheTestEmailToTheAdministrator() throws Exception {
        String subject = uniqueSubject();
        String id = idOf(create(subject + " {{firstName}}", 0,
            "<p>Bonjour {{firstName}},</p><p><a class=\\\"button\\\" href=\\\"{{frontendUrl}}/start\\\">Commencer</a></p>")
            .andReturn().getResponse().getContentAsString());

        mockMvc.perform(post(BASE + "/" + id + "/test").with(user(admin)).with(csrf()))
            .andExpect(status().isAccepted());
        drainOutbox();

        String text = mailpitClient.text(admin.getUsername(), subject + " Ada");
        assertThat(text)
            .contains("Bonjour Ada,")
            .contains("Commencer (https://app.example.com/start)")
            .contains("Ne plus recevoir ces emails : https://app.example.com/unsubscribe?token=");
    }

    // ---------- Status and daily run ----------

    @Test
    void shouldSendOnlyWhileActiveAndNeverTwice() throws Exception {
        String subject = uniqueSubject();
        String id = idOf(create(subject, 0, "<p>Version 1</p>").andReturn().getResponse().getContentAsString());
        AuthenticatedUser newcomer = newUser("Zoé", false);

        // Paused: nothing
        runAndDrain();
        assertThat(mailpitClient.count(newcomer.getUsername(), subject)).isZero();

        // Active: sent once
        mockMvc.perform(post(BASE + "/" + id + "/activate").with(user(admin)).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACTIVE"));
        runAndDrain();
        runAndDrain();
        assertThat(mailpitClient.text(newcomer.getUsername(), subject)).contains("Version 1");

        // Edited: not sent again to users who already got it
        mockMvc.perform(put(BASE + "/" + id).with(user(admin)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body(subject, 0, "<p>Version 2</p>")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.bodyHtml").value("<p>Version 2</p>"));
        runAndDrain();
        assertThat(mailpitClient.count(newcomer.getUsername(), subject)).isEqualTo(1);

        // ...but sent, edited, to a user not handled yet
        AuthenticatedUser later = newUser("Léa", false);
        runAndDrain();
        assertThat(mailpitClient.text(later.getUsername(), subject)).contains("Version 2");
    }

    @Test
    void shouldStopSendingOnceArchivedAndFreezeTheEmail() throws Exception {
        String subject = uniqueSubject();
        String id = idOf(create(subject, 0, "<p>x</p>").andReturn().getResponse().getContentAsString());
        mockMvc.perform(post(BASE + "/" + id + "/activate").with(user(admin)).with(csrf()))
            .andExpect(status().isOk());

        mockMvc.perform(post(BASE + "/" + id + "/archive").with(user(admin)).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ARCHIVED"));
        AuthenticatedUser newcomer = newUser("Zoé", false);
        runAndDrain();
        assertThat(mailpitClient.count(newcomer.getUsername(), subject)).isZero();

        mockMvc.perform(post(BASE + "/" + id + "/activate").with(user(admin)).with(csrf()))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Onboarding email archived"));
        mockMvc.perform(put(BASE + "/" + id).with(user(admin)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body(subject, 0, "<p>y</p>")))
            .andExpect(status().isConflict());
        mockMvc.perform(post(BASE + "/" + id + "/archive").with(user(admin)).with(csrf()))
            .andExpect(status().isOk());

        // Hidden from the default listing
        mockMvc.perform(get(BASE).with(user(admin)))
            .andExpect(jsonPath("$[?(@.id == '" + id + "')]").isEmpty());
        mockMvc.perform(get(BASE).param("includeArchived", "true").with(user(admin)))
            .andExpect(jsonPath("$[?(@.id == '" + id + "')].status").value("ARCHIVED"));
    }

    // ---------- Helpers ----------

    private ResultActions create(String subject, int delayDays, String bodyHtml) throws Exception {
        return mockMvc.perform(post(BASE).with(user(admin)).with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body(subject, delayDays, bodyHtml)));
    }

    /** {@code bodyHtml} is inserted as is in the JSON string: escape its quotes. */
    private static String body(String subject, int delayDays, String bodyHtml) {
        return """
            { "name": "Test", "delayDays": %d, "audience": "ALL", "subject": "%s", "bodyHtml": "%s" }
            """.formatted(delayDays, subject, bodyHtml);
    }

    private String idOf(String json) {
        return jsonMapper.readTree(json).path("id").asString();
    }

    private void runAndDrain() {
        sendOnboardingEmails.execute();
        drainOutbox();
    }

    private void drainOutbox() {
        while (dispatcher.dispatchPending() > 0) {
            // every pending email, signup verifications included
        }
    }

    private AuthenticatedUser newUser(String firstName, boolean platformAdministrator) {
        String email = UUID.randomUUID() + "@acme.com";
        UserId userId = UserId.from(createUserUseCase
            .execute(new CreateUserCommand(email, firstName, "Doe", "ABC123456789"))
            .id());
        TestUsers.markEmailVerified(userRepository, userId);
        if (platformAdministrator) {
            bootstrapPlatformAdminUseCase.execute(new BootstrapPlatformAdminCommand(email));
        }
        String hash = userCredentialRepository.findPasswordHashByUserId(userId).orElseThrow();
        return new AuthenticatedUser(userId, new Email(email), hash, true, platformAdministrator);
    }

    private static AuthenticatedUser withAdminAuthority(AuthenticatedUser user) {
        return new AuthenticatedUser(user.getUserId(), user.getEmail(), user.getPassword(), true, true);
    }

    private static String uniqueSubject() {
        return "Onboarding " + UUID.randomUUID();
    }
}
