package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.application.port.in.admin.PlatformAccessDeniedException;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminCommand;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminUseCase;
import com.aiplatform.middleware.application.port.in.admin.user.AdminUserCommand;
import com.aiplatform.middleware.application.port.in.admin.user.platformadmin.RevokePlatformAdminUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.email.outbox.EmailOutboxDispatcher;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;
import com.aiplatform.middleware.support.AccountTestClient;
import com.aiplatform.middleware.support.MailpitClient;

/**
 * /api/admin/users and /api/admin/audit-events against PostgreSQL and
 * Mailpit: access, search, suspension and administrator role with their
 * effect on real sessions, safety rules, emails, and the audit log.
 *
 * <p>The database is shared by the tests of the class: each test creates its
 * own users and filters on them (unique names, target ids).
 */
@SpringBootTest(properties = {
    "app.frontend-url=https://app.example.com",
    "app.public-api-url=https://api.example.com"
})
@AutoConfigureMockMvc
@Testcontainers
class PlatformAdministrationIntegrationTest {

    private static final String USERS = "/api/admin/users";
    private static final String AUDIT = "/api/admin/audit-events";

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

    @Autowired private MockMvc mockMvc;
    @Autowired private CreateUserUseCase createUserUseCase;
    @Autowired private BootstrapPlatformAdminUseCase bootstrapPlatformAdminUseCase;
    @Autowired private RevokePlatformAdminUseCase revokePlatformAdminUseCase;
    @Autowired private UserRepository userRepository;
    @Autowired private UserCredentialRepository userCredentialRepository;
    @Autowired private OrganizationRepository organizationRepository;
    @Autowired private OrganizationMembershipRepository membershipRepository;
    @Autowired private EmailOutboxDispatcher dispatcher;

    private MailpitClient mailpitClient;
    private AccountTestClient client;
    private AuthenticatedUser admin;

    @BeforeEach
    void setUp() {
        mailpitClient = new MailpitClient(mailpit);
        client = new AccountTestClient(mockMvc);
        admin = newUser("Ada", "Admin" + token(), true);
    }

    // ---------- Access ----------

    @Test
    void shouldReserveTheEndpointsToPlatformAdministrators() throws Exception {
        AuthenticatedUser regular = newUser("John", "Doe", false);

        mockMvc.perform(get(USERS)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(AUDIT)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(USERS).with(user(regular))).andExpect(status().isForbidden());
        mockMvc.perform(get(AUDIT).with(user(regular))).andExpect(status().isForbidden());
        // CSRF required on writes
        mockMvc.perform(post(USERS + "/" + regular.getUserId().value() + "/suspend").with(user(admin)))
            .andExpect(status().isForbidden());
    }

    // ---------- List and detail ----------

    @Test
    void shouldSearchAndFilterUsers() throws Exception {
        String lastName = "Search" + token();
        AuthenticatedUser alice = newUser("Alice", lastName, false);
        AuthenticatedUser bob = newUser("Bob", lastName, true);
        newUser("Carol", "Other" + token(), false);
        suspendDirectly(alice);

        mockMvc.perform(get(USERS).with(user(admin)).param("q", lastName.toUpperCase()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            // newest first
            .andExpect(jsonPath("$.items[0].id").value(bob.getUserId().value().toString()))
            .andExpect(jsonPath("$.items[0].platformAdmin").value(true))
            .andExpect(jsonPath("$.items[1].status").value("SUSPENDED"));

        mockMvc.perform(get(USERS).with(user(admin)).param("q", lastName).param("status", "SUSPENDED"))
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.items[0].firstName").value("Alice"));

        mockMvc.perform(get(USERS).with(user(admin)).param("q", lastName).param("platformAdmin", "true"))
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.items[0].firstName").value("Bob"));

        // LIKE wildcards are searched literally
        mockMvc.perform(get(USERS).with(user(admin)).param("q", "%"))
            .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get(USERS).with(user(admin)).param("status", "UNKNOWN"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(get(USERS).with(user(admin)).param("size", "101"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldShowTheDetailOfAUserWithTheirOrganizations() throws Exception {
        AuthenticatedUser jane = newUser("Jane", "Doe", false);
        Organization acme = Organization.create("Acme " + token(), Instant.now());
        organizationRepository.save(acme);
        membershipRepository.save(OrganizationMembership.create(
            acme.getId(), jane.getUserId(), OrganizationRole.ADMIN, Instant.now()));

        mockMvc.perform(get(USERS + "/" + jane.getUserId().value()).with(user(admin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.email").value(jane.getEmail().value()))
            .andExpect(jsonPath("$.user.emailVerified").value(true))
            .andExpect(jsonPath("$.memberships[0].organizationName").value(acme.getName()))
            .andExpect(jsonPath("$.memberships[0].role").value("ADMIN"))
            .andExpect(jsonPath("$.memberships[0].status").value("ACTIVE"));

        mockMvc.perform(get(USERS + "/" + UUID.randomUUID()).with(user(admin)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("User not found"));
    }

    // ---------- Suspension ----------

    @Test
    void shouldSuspendAUserCloseTheirSessionsAndLetThemBackIn() throws Exception {
        String email = AccountTestClient.uniqueEmail();
        client.register(email);
        MockHttpSession session = client.loginSession(email, AccountTestClient.PASSWORD);
        String userId = idOf(email);

        mockMvc.perform(post(USERS + "/" + userId + "/suspend").with(user(admin)).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.status").value("SUSPENDED"));

        client.me(session).andExpect(status().isUnauthorized());
        client.login(email, AccountTestClient.PASSWORD, AccountTestClient.uniqueIp())
            .andExpect(status().isUnauthorized());

        // Suspending again changes nothing: no second email
        mockMvc.perform(post(USERS + "/" + userId + "/suspend").with(user(admin)).with(csrf()))
            .andExpect(status().isOk());

        mockMvc.perform(post(USERS + "/" + userId + "/unsuspend").with(user(admin)).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.status").value("ACTIVE"));
        client.loginSession(email, AccountTestClient.PASSWORD);

        drainOutbox();
        assertThat(mailpitClient.count(email, "Votre compte a été suspendu")).isEqualTo(1);
        assertThat(mailpitClient.text(email, "Votre compte a été réactivé")).contains("https://app.example.com");

        mockMvc.perform(get(AUDIT).with(user(admin)).param("targetType", "USER").param("targetId", userId))
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.items[0].action").value("USER_UNSUSPENDED"))
            .andExpect(jsonPath("$.items[1].action").value("USER_SUSPENDED"))
            .andExpect(jsonPath("$.items[1].actorId").value(admin.getUserId().value().toString()))
            .andExpect(jsonPath("$.items[1].actorEmail").value(admin.getEmail().value()))
            .andExpect(jsonPath("$.items[1].targetEmail").value(email));
    }

    // ---------- Platform administrator role ----------

    @Test
    void shouldGrantAndRevokeTheRoleClosingTheSessionEachTime() throws Exception {
        String email = AccountTestClient.uniqueEmail();
        client.register(email);
        MockHttpSession beforeGrant = client.loginSession(email, AccountTestClient.PASSWORD);
        String userId = idOf(email);

        mockMvc.perform(post(USERS + "/" + userId + "/platform-admin").with(user(admin)).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.platformAdmin").value(true));

        // The role is in the session from the next login on
        client.me(beforeGrant).andExpect(status().isUnauthorized());
        MockHttpSession asAdmin = client.loginSession(email, AccountTestClient.PASSWORD);
        mockMvc.perform(get(USERS).session(asAdmin)).andExpect(status().isOk());

        mockMvc.perform(delete(USERS + "/" + userId + "/platform-admin").with(user(admin)).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.platformAdmin").value(false));

        mockMvc.perform(get(USERS).session(asAdmin)).andExpect(status().isUnauthorized());
        MockHttpSession asRegular = client.loginSession(email, AccountTestClient.PASSWORD);
        mockMvc.perform(get(USERS).session(asRegular)).andExpect(status().isForbidden());

        drainOutbox();
        assertThat(mailpitClient.count(email, "Vous êtes administrateur de la plateforme")).isEqualTo(1);
        assertThat(mailpitClient.count(email, "Vous n'êtes plus administrateur de la plateforme")).isEqualTo(1);
    }

    @Test
    void shouldRefuseActionsBrokenBySafetyRules() throws Exception {
        String self = admin.getUserId().value().toString();

        mockMvc.perform(post(USERS + "/" + self + "/suspend").with(user(admin)).with(csrf()))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Cannot act on yourself"));
        mockMvc.perform(delete(USERS + "/" + self + "/platform-admin").with(user(admin)).with(csrf()))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Cannot act on yourself"));

        AuthenticatedUser suspended = newUser("Sam", "Suspended", false);
        suspendDirectly(suspended);
        mockMvc.perform(post(USERS + "/" + suspended.getUserId().value() + "/platform-admin")
                .with(user(admin)).with(csrf()))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Account not active"));

        mockMvc.perform(post(USERS + "/" + UUID.randomUUID() + "/suspend").with(user(admin)).with(csrf()))
            .andExpect(status().isNotFound());

        mockMvc.perform(get(AUDIT).with(user(admin)).param("actorId", self))
            .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void shouldKeepAnAdministratorWhenTwoRemoveEachOtherAtTheSameTime() throws Exception {
        AuthenticatedUser first = newUser("First", "Admin", true);
        AuthenticatedUser second = newUser("Second", "Admin", true);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            List<Future<Boolean>> outcomes = new ArrayList<>();
            for (AuthenticatedUser[] pair : new AuthenticatedUser[][] {{first, second}, {second, first}}) {
                outcomes.add(executor.submit(() -> {
                    start.await();
                    try {
                        revokePlatformAdminUseCase.execute(
                            new AdminUserCommand(pair[1].getUserId(), pair[0].getUserId()));
                        return true;
                    } catch (PlatformAccessDeniedException exception) {
                        return false;
                    }
                }));
            }
            start.countDown();

            int succeeded = 0;
            for (Future<Boolean> outcome : outcomes) {
                succeeded += outcome.get(30, TimeUnit.SECONDS) ? 1 : 0;
            }
            assertThat(succeeded).isEqualTo(1);
        } finally {
            executor.shutdownNow();
        }

        boolean firstIsAdmin = userRepository.findById(first.getUserId()).orElseThrow().isPlatformAdmin();
        boolean secondIsAdmin = userRepository.findById(second.getUserId()).orElseThrow().isPlatformAdmin();
        assertThat(firstIsAdmin ^ secondIsAdmin).as("exactly one still administrator").isTrue();
    }

    // ---------- Audit log ----------

    @Test
    void shouldRecordSensitiveAccountEvents() throws Exception {
        String email = AccountTestClient.uniqueEmail();
        client.register(email);
        MockHttpSession session = client.loginSession(email, AccountTestClient.PASSWORD);
        String userId = idOf(email);

        mockMvc.perform(post("/api/auth/me/password").session(session).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "currentPassword": "%s", "newPassword": "MyOtherPassword456" }
                    """.formatted(AccountTestClient.PASSWORD)))
            .andExpect(status().isNoContent());

        mockMvc.perform(get(AUDIT).with(user(admin)).param("targetType", "USER").param("targetId", userId))
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.items[0].action").value("PASSWORD_CHANGED"))
            .andExpect(jsonPath("$.items[0].actorEmail").value(email));

        // Five failures lock the typed email, even without account: one event, not one per attempt
        String typed = AccountTestClient.uniqueEmail();
        String ip = AccountTestClient.uniqueIp();
        for (int i = 0; i < 6; i++) {
            client.login(typed, "WrongPassword123", ip);
        }

        mockMvc.perform(get(AUDIT).with(user(admin))
                .param("targetType", "LOGIN").param("targetId", typed).param("action", "LOGIN_LOCKED"))
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.items[0].actorId").doesNotExist())
            .andExpect(jsonPath("$.items[0].details.keyType").value("ACCOUNT"));
    }

    @Test
    void shouldRejectInconsistentAuditFilters() throws Exception {
        mockMvc.perform(get(AUDIT).with(user(admin)).param("targetId", "x"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(get(AUDIT).with(user(admin))
                .param("from", "2026-03-02T00:00:00Z").param("to", "2026-03-01T00:00:00Z"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(get(AUDIT).with(user(admin)).param("action", "NOTHING"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(get(AUDIT).with(user(admin)).param("from", "2026-03-01T00:00:00Z"))
            .andExpect(status().isOk());
    }

    // ---------- Helpers ----------

    private AuthenticatedUser newUser(String firstName, String lastName, boolean platformAdministrator) {
        String email = UUID.randomUUID() + "@acme.com";
        UserId userId = UserId.from(createUserUseCase
            .execute(new CreateUserCommand(email, firstName, lastName, "ABC123456789"))
            .id());
        var user = userRepository.findById(userId).orElseThrow();
        user.verifyEmail(Instant.now());
        userRepository.save(user);
        if (platformAdministrator) {
            bootstrapPlatformAdminUseCase.execute(new BootstrapPlatformAdminCommand(email));
        }
        String hash = userCredentialRepository.findPasswordHashByUserId(userId).orElseThrow();
        return new AuthenticatedUser(userId, new Email(email), hash, true, platformAdministrator);
    }

    private void suspendDirectly(AuthenticatedUser target) {
        var user = userRepository.findById(target.getUserId()).orElseThrow();
        user.suspend(Instant.now());
        userRepository.save(user);
    }

    private String idOf(String email) {
        return userRepository.findByEmail(new Email(email)).orElseThrow().getId().value().toString();
    }

    private void drainOutbox() {
        while (dispatcher.dispatchPending() > 0) {
            // every pending email, signup verifications included
        }
    }

    private static String token() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
