package com.aiplatform.middleware.infrastructure.adapter.in.web.invitation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxDispatcher;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxJpaEntity;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxJpaRepository;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;
import com.aiplatform.middleware.support.TestUsers;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Invitation by email, end to end: invite → outbox → SMTP (Mailpit) → link →
 * lookup → sign up or log in → accept.
 */
@SpringBootTest(properties = "app.frontend-url=https://app.example.com")
@AutoConfigureMockMvc
@Testcontainers
class OrganizationInvitationIntegrationTest {

    private static final int MAILPIT_SMTP_PORT = 1025;
    private static final int MAILPIT_HTTP_PORT = 8025;
    private static final Pattern LINK = Pattern.compile(
        Pattern.quote("https://app.example.com/invitations/accept?token=") + "([A-Za-z0-9_-]+)"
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

    @Autowired private MockMvc mockMvc;
    @Autowired private EmailOutboxDispatcher dispatcher;
    @Autowired private EmailOutboxJpaRepository outboxRepository;
    @Autowired private CreateUserUseCase createUserUseCase;
    @Autowired private CreateOrganizationUseCase createOrganizationUseCase;
    @Autowired private AddOrganizationMemberUseCase addOrganizationMemberUseCase;
    @Autowired private UserRepository userRepository;
    @Autowired private UserCredentialRepository userCredentialRepository;
    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private OrganizationMembershipRepository membershipRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    private AuthenticatedUser admin;
    private AuthenticatedUser member;
    private UUID organizationId;

    @BeforeEach
    void setUp() {
        admin = newUser(uniqueEmail(), true);
        member = newUser(uniqueEmail(), true);
        organizationId = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Acme", admin.getUserId()))
            .id();
        addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            OrganizationId.from(organizationId), admin.getUserId(), member.getUserId(), OrganizationRole.MEMBER));
    }

    // ---------- Full flow ----------

    @Test
    void shouldLetNewPersonSignUpAndJoinWithLinkReceivedBySmtp() throws Exception {
        String email = uniqueEmail();

        invite(admin, email, "ADMIN")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.role").value("ADMIN"))
            .andExpect(jsonPath("$.invitedBy").value(admin.getUserId().value().toString()))
            .andExpect(jsonPath("$.expired").value(false));

        // Other tests of this class left verification emails in the outbox:
        // drain it, one batch is not enough
        while (dispatcher.dispatchPending() > 0) {
            // next batch
        }
        JsonNode message = mailpitMessageTo(email);
        assertThat(message.path("Subject").asString()).isEqualTo("John Doe vous invite à rejoindre Acme sur AI Platform");
        assertThat(message.path("Text").asString()).contains("en tant qu'administrateur");
        String token = tokenIn(message.path("Text").asString());

        // Logged out: the front end shows who invites and which address to use
        lookup(token)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.organizationName").value("Acme"))
            .andExpect(jsonPath("$.inviterFirstName").value("John"))
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.role").value("ADMIN"));

        // Signs up with that address (email not verified yet), then accepts
        AuthenticatedUser invitee = newUser(email, false);
        accept(invitee, token)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.organizationId").value(organizationId.toString()))
            .andExpect(jsonPath("$.userId").value(invitee.getUserId().value().toString()))
            .andExpect(jsonPath("$.role").value("ADMIN"))
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Opening the link proved the address
        assertThat(userRepository.findById(invitee.getUserId()).orElseThrow().isEmailVerified()).isTrue();
        mockMvc.perform(get("/api/organizations/{id}", organizationId).with(user(invitee)))
            .andExpect(status().isOk());

        // Second click: same membership; the link no longer describes anything
        accept(invitee, token).andExpect(status().isOk());
        lookup(token)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid invitation"));
        listInvitations(admin).andExpect(jsonPath("$.invitations.length()").value(0));
    }

    @Test
    void shouldLetExistingUserJoinOnlyWithTheInvitedAccount() throws Exception {
        AuthenticatedUser existing = newUser(uniqueEmail(), true);
        invite(admin, existing.getUsername().toUpperCase(), "MEMBER").andExpect(status().isCreated());
        String token = latestOutboxToken(existing.getUsername());

        accept(member, token)
            .andExpect(status().isForbidden())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Invitation for another email"));

        accept(existing, token)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("MEMBER"));
    }

    // ---------- Administration ----------

    @Test
    void shouldReplacePendingInvitationWhenInvitingAgain() throws Exception {
        String email = uniqueEmail();
        invite(admin, email, "MEMBER").andExpect(status().isCreated());
        String firstToken = latestOutboxToken(email);

        invite(admin, email, "ADMIN").andExpect(status().isCreated());
        String secondToken = latestOutboxToken(email);

        listInvitations(admin)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.invitations.length()").value(1))
            .andExpect(jsonPath("$.invitations[0].role").value("ADMIN"));
        lookup(firstToken).andExpect(jsonPath("$.title").value("Invalid invitation"));
        lookup(secondToken).andExpect(status().isOk());
    }

    @Test
    void shouldRefuseToInviteExistingMember() throws Exception {
        invite(admin, member.getUsername(), "MEMBER")
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Membership already exists"));

        assertThat(outboxRowsFor(member.getUsername())).isEmpty();
    }

    @Test
    void shouldRevokeInvitation() throws Exception {
        String email = uniqueEmail();
        String invitationId = idOf(invite(admin, email, "MEMBER"));
        String token = latestOutboxToken(email);

        perform(delete(invitationsUrl() + "/" + invitationId).with(csrf()), admin)
            .andExpect(status().isNoContent());
        // Idempotent
        perform(delete(invitationsUrl() + "/" + invitationId).with(csrf()), admin)
            .andExpect(status().isNoContent());

        lookup(token).andExpect(jsonPath("$.title").value("Invalid invitation"));
        listInvitations(admin).andExpect(jsonPath("$.invitations.length()").value(0));
    }

    @Test
    void shouldReportInvitationOfAnotherOrganizationAsNotFound() throws Exception {
        UUID otherOrganization = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Globex", admin.getUserId()))
            .id();
        String invitationId = idOf(invite(admin, uniqueEmail(), "MEMBER"));

        perform(delete("/api/organizations/" + otherOrganization + "/invitations/" + invitationId).with(csrf()), admin)
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Invitation not found"));
    }

    @Test
    void shouldReserveInvitationsToAdministrators() throws Exception {
        invite(member, uniqueEmail(), "MEMBER")
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Organization access denied"));
        listInvitations(member)
            .andExpect(status().isForbidden());

        AuthenticatedUser outsider = newUser(uniqueEmail(), true);
        listInvitations(outsider)
            .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectInvalidInvitationRequest() throws Exception {
        invite(admin, "not-an-email", "MEMBER").andExpect(status().isBadRequest());
        invite(admin, "jane@localhost", "MEMBER").andExpect(status().isBadRequest());
        invite(admin, uniqueEmail(), "BOSS").andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectInvitationWithoutCsrfToken() throws Exception {
        String email = uniqueEmail();
        perform(post(invitationsUrl())
                .contentType(MediaType.APPLICATION_JSON)
                .content(invitationBody(email, "MEMBER")), admin)
            .andExpect(status().isForbidden());

        assertThat(outboxRowsFor(email)).isEmpty();
    }

    // ---------- Link rules ----------

    @Test
    void shouldRejectExpiredInvitation() throws Exception {
        String email = uniqueEmail();
        invite(admin, email, "MEMBER");
        String token = latestOutboxToken(email);
        jdbcTemplate.update(
            "UPDATE organization_invitations SET created_at = created_at - interval '8 days', "
                + "expires_at = expires_at - interval '8 days' WHERE email = ?",
            email);

        lookup(token)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invitation expired"));
        accept(newUser(email, true), token)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invitation expired"));
        listInvitations(admin)
            .andExpect(jsonPath("$.invitations[0].expired").value(true));
    }

    @Test
    void shouldRefuseToJoinSuspendedOrganization() throws Exception {
        AuthenticatedUser invitee = newUser(uniqueEmail(), true);
        invite(admin, invitee.getUsername(), "MEMBER");
        String token = latestOutboxToken(invitee.getUsername());

        Organization organization = organizationRepository.findById(OrganizationId.from(organizationId)).orElseThrow();
        organization.suspend(java.time.Instant.now());
        organizationRepository.save(organization);

        accept(invitee, token)
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Organization suspended"));
        assertThat(membershipRepository.existsByOrganizationIdAndUserId(
            OrganizationId.from(organizationId), invitee.getUserId())).isFalse();
    }

    @Test
    void shouldRejectUnknownToken() throws Exception {
        lookup("not-a-real-token")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("Invalid invitation"));
        accept(member, "not-a-real-token")
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRequireSessionToAccept() throws Exception {
        mockMvc.perform(post("/api/invitations/accept")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(tokenBody("whatever")))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRequireCsrfTokenToLookup() throws Exception {
        mockMvc.perform(post(OrganizationInvitationController.LOOKUP_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content(tokenBody("whatever")))
            .andExpect(status().isForbidden());
    }

    // ---------- Helpers ----------

    private ResultActions perform(MockHttpServletRequestBuilder request, AuthenticatedUser requester) throws Exception {
        return mockMvc.perform(request.with(user(requester)));
    }

    private ResultActions invite(AuthenticatedUser requester, String email, String role) throws Exception {
        return perform(post(invitationsUrl())
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(invitationBody(email, role)), requester);
    }

    private ResultActions listInvitations(AuthenticatedUser requester) throws Exception {
        return perform(get(invitationsUrl()), requester);
    }

    /** Anonymous, as from the link opened logged out. */
    private ResultActions lookup(String token) throws Exception {
        return mockMvc.perform(post(OrganizationInvitationController.LOOKUP_PATH)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(tokenBody(token)));
    }

    private ResultActions accept(AuthenticatedUser requester, String token) throws Exception {
        return perform(post("/api/invitations/accept")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(tokenBody(token)), requester);
    }

    private String invitationsUrl() {
        return "/api/organizations/" + organizationId + "/invitations";
    }

    private String idOf(ResultActions created) throws Exception {
        String body = created.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return jsonMapper.readTree(body).path("id").asString();
    }

    private static String invitationBody(String email, String role) {
        return """
            { "email": "%s", "role": "%s" }
            """.formatted(email, role);
    }

    private static String tokenBody(String token) {
        return """
            { "token": "%s" }
            """.formatted(token);
    }

    private static String uniqueEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    private AuthenticatedUser newUser(String email, boolean verified) {
        UserId userId = UserId.from(createUserUseCase
            .execute(new CreateUserCommand(email, "John", "Doe", "ABC123456789"))
            .id());
        if (verified) {
            TestUsers.markEmailVerified(userRepository, userId);
        }
        String hash = userCredentialRepository.findPasswordHashByUserId(userId).orElseThrow();
        return new AuthenticatedUser(userId, new Email(email), hash, true);
    }

    private List<EmailOutboxJpaEntity> outboxRowsFor(String email) {
        return outboxRepository.findAll().stream()
            .filter(row -> row.getRecipient().equals(email))
            .filter(row -> row.getTemplate().equals("ORGANIZATION_INVITATION"))
            .sorted(Comparator.comparing(EmailOutboxJpaEntity::getCreatedAt))
            .toList();
    }

    /** Raw token of the latest invitation queued for this address (not sent yet, so params are still there). */
    private String latestOutboxToken(String email) {
        return outboxRowsFor(email).getLast().getParams().get("token");
    }

    private JsonNode mailpitMessageTo(String email) throws Exception {
        String query = URLEncoder.encode("to:\"" + email + "\"", StandardCharsets.UTF_8);
        JsonNode search = mailpitGet("/api/v1/search?query=" + query);
        assertThat(search.path("messages").size()).isEqualTo(1);
        return mailpitGet("/api/v1/message/" + search.path("messages").get(0).path("ID").asString());
    }

    private static String tokenIn(String text) {
        Matcher matcher = LINK.matcher(text);
        assertThat(matcher.find()).as("invitation link in the email").isTrue();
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
