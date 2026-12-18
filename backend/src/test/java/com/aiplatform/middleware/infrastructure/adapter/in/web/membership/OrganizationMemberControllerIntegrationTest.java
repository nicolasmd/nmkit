package com.aiplatform.middleware.infrastructure.adapter.in.web.membership;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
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
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.support.TestUsers;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.organization.LastOrganizationAdministratorException;
import com.aiplatform.middleware.application.port.in.organization.member.changerole.ChangeOrganizationMemberRoleCommand;
import com.aiplatform.middleware.application.port.in.organization.member.changerole.ChangeOrganizationMemberRoleUseCase;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * /api/organizations/{organizationId}/members: any active member may read the
 * members, only active ADMIN members may change them. The controller reads
 * the requester id from the session, so the requests use a real
 * AuthenticatedUser (not @WithMockUser).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class OrganizationMemberControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;


    @Autowired

    private UserRepository userRepository;

    @Autowired
    private CreateOrganizationUseCase createOrganizationUseCase;

    @Autowired
    private CreateUserUseCase createUserUseCase;

    @Autowired
    private AddOrganizationMemberUseCase addOrganizationMemberUseCase;

    @Autowired
    private UserCredentialRepository userCredentialRepository;

    @Autowired
    private OrganizationMembershipRepository organizationMembershipRepository;

    @Autowired
    private ChangeOrganizationMemberRoleUseCase changeOrganizationMemberRoleUseCase;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Container
    static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:17");

    private AuthenticatedUser admin;
    private AuthenticatedUser member;
    private AuthenticatedUser outsider;
    private UUID organizationId;
    private UUID newUserId;

    @BeforeEach
    void setUp() {
        admin = newAuthenticatedUser();
        member = newAuthenticatedUser();
        outsider = newAuthenticatedUser();

        // The creator becomes ADMIN
        organizationId = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Acme", admin.getUserId()))
            .id();

        addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            admin.getUserId(),
            member.getUserId(),
            OrganizationRole.MEMBER
        ));

        // The user the tests try to add
        newUserId = newAuthenticatedUser().getUserId().value();
    }

    @Test
    void shouldAddMemberWhenRequesterIsAdministrator() throws Exception {
        addMember(admin, organizationId, body(newUserId, "ADMIN"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.organizationId").value(organizationId.toString()))
            .andExpect(jsonPath("$.userId").value(newUserId.toString()))
            .andExpect(jsonPath("$.role").value("ADMIN"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.firstName").value("John"))
            .andExpect(jsonPath("$.lastName").value("Doe"))
            .andExpect(jsonPath("$.email").exists())
            .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void shouldReturnForbiddenWhenRequesterIsNotAdministrator() throws Exception {
        addMember(member, organizationId, body(newUserId, "MEMBER"))
            .andExpect(status().isForbidden())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Organization access denied"));

        assertNotMember(newUserId);
    }

    @Test
    void shouldReturnNotFoundWhenRequesterIsNotMember() throws Exception {
        addMember(outsider, organizationId, body(newUserId, "MEMBER"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Organization not found"));

        assertNotMember(newUserId);
    }

    @Test
    void shouldRejectUnknownRole() throws Exception {
        addMember(admin, organizationId, body(newUserId, "BOSS"))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void shouldRejectMissingFields() throws Exception {
        addMember(admin, organizationId, "{}")
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errors.length()").value(2));
    }

    @Test
    void shouldReturnNotFoundWhenOrganizationDoesNotExist() throws Exception {
        addMember(admin, UUID.randomUUID(), body(newUserId, "MEMBER"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Organization not found"));
    }

    @Test
    void shouldReturnNotFoundWhenUserDoesNotExist() throws Exception {
        addMember(admin, organizationId, body(UUID.randomUUID(), "MEMBER"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void shouldReturnConflictWhenUserIsAlreadyMember() throws Exception {
        addMember(admin, organizationId, body(member.getUserId().value(), "MEMBER"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Membership already exists"));
    }

    @Test
    void shouldRejectRequestWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/organizations/{organizationId}/members", organizationId)
                .with(user(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(newUserId, "MEMBER")))
            .andExpect(status().isForbidden());

        assertNotMember(newUserId);
    }

    @Test
    void shouldRejectAnonymousRequest() throws Exception {
        mockMvc.perform(post("/api/organizations/{organizationId}/members", organizationId)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(newUserId, "MEMBER")))
            .andExpect(status().isUnauthorized());
    }

    // --- GET /members ---------------------------------------------------

    @Test
    void shouldListMembersToAnyActiveMember() throws Exception {
        perform(get(membersUrl(organizationId)), member)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.members.length()").value(2))
            // Oldest first: the creator, then the member added in setUp
            .andExpect(jsonPath("$.members[0].userId").value(admin.getUserId().value().toString()))
            .andExpect(jsonPath("$.members[0].role").value("ADMIN"))
            .andExpect(jsonPath("$.members[0].email").value(admin.getUsername()))
            .andExpect(jsonPath("$.members[1].userId").value(member.getUserId().value().toString()))
            .andExpect(jsonPath("$.members[1].role").value("MEMBER"))
            .andExpect(jsonPath("$.members[1].firstName").value("John"));
    }

    @Test
    void shouldListSuspendedMembers() throws Exception {
        perform(post(memberUrl(member) + "/suspend").with(csrf()), admin)
            .andExpect(status().isOk());

        perform(get(membersUrl(organizationId)), admin)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.members[1].status").value("SUSPENDED"));
    }

    @Test
    void shouldHideMembersFromNonMember() throws Exception {
        perform(get(membersUrl(organizationId)), outsider)
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Organization not found"));
    }

    @Test
    void shouldRejectAnonymousListing() throws Exception {
        mockMvc.perform(get(membersUrl(organizationId)))
            .andExpect(status().isUnauthorized());
    }

    // --- GET /members/{userId} ------------------------------------------

    @Test
    void shouldGetOneMember() throws Exception {
        perform(get(memberUrl(admin)), member)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.userId").value(admin.getUserId().value().toString()))
            .andExpect(jsonPath("$.role").value("ADMIN"))
            .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void shouldReportMemberNotFound() throws Exception {
        perform(get(membersUrl(organizationId) + "/" + newUserId), admin)
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Member not found"));
    }

    @Test
    void shouldHideMemberFromNonMember() throws Exception {
        perform(get(memberUrl(admin)), outsider)
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Organization not found"));
    }

    // --- PUT /members/{userId}/role -------------------------------------

    @Test
    void shouldPromoteMember() throws Exception {
        changeRole(admin, member, "ADMIN")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("ADMIN"));

        assertThat(membership(member).getRole()).isEqualTo(OrganizationRole.ADMIN);
    }

    @Test
    void shouldRejectDemotingTheLastAdministrator() throws Exception {
        changeRole(admin, admin, "MEMBER")
            .andExpect(status().isConflict())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Last administrator"));

        assertThat(membership(admin).getRole()).isEqualTo(OrganizationRole.ADMIN);
    }

    @Test
    void shouldLetAdministratorDemoteThemselvesWhenAnotherOneRemains() throws Exception {
        changeRole(admin, member, "ADMIN").andExpect(status().isOk());

        changeRole(admin, admin, "MEMBER")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("MEMBER"));

        // No longer an administrator: further changes are refused
        changeRole(admin, member, "MEMBER")
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Organization access denied"));
    }

    @Test
    void shouldForbidRoleChangeToNonAdministrator() throws Exception {
        changeRole(member, member, "ADMIN")
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Organization access denied"));

        assertThat(membership(member).getRole()).isEqualTo(OrganizationRole.MEMBER);
    }

    @Test
    void shouldRejectInvalidRole() throws Exception {
        perform(put(memberUrl(member) + "/role").with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{}"), admin)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.length()").value(1));

        changeRole(admin, member, "BOSS")
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectRoleChangeWithoutCsrfToken() throws Exception {
        perform(put(memberUrl(member) + "/role")
                .contentType(MediaType.APPLICATION_JSON).content(roleBody("ADMIN")), admin)
            .andExpect(status().isForbidden());

        assertThat(membership(member).getRole()).isEqualTo(OrganizationRole.MEMBER);
    }

    @Test
    void shouldKeepAnAdministratorWhenTwoDemoteThemselvesConcurrently() throws Exception {
        // Repeated: a race only shows up now and then without the lock
        for (int round = 0; round < 10; round++) {
            AuthenticatedUser first = newAuthenticatedUser();
            AuthenticatedUser second = newAuthenticatedUser();
            OrganizationId orgId = OrganizationId.from(createOrganizationUseCase
                .execute(new CreateOrganizationCommand("Race " + round, first.getUserId()))
                .id());
            addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
                orgId, first.getUserId(), second.getUserId(), OrganizationRole.ADMIN));

            List<Throwable> failures = runConcurrently(
                () -> demote(orgId, first),
                () -> demote(orgId, second)
            );

            assertThat(organizationMembershipRepository.countActiveAdministrators(orgId))
                .as("round %d", round)
                .isEqualTo(1);
            assertThat(failures)
                .as("round %d", round)
                .singleElement()
                .isInstanceOf(LastOrganizationAdministratorException.class);
        }
    }

    // --- POST /members/{userId}/suspend and /reactivate ------------------

    @Test
    void shouldSuspendAndReactivateMember() throws Exception {
        perform(post(memberUrl(member) + "/suspend").with(csrf()), admin)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SUSPENDED"))
            .andExpect(jsonPath("$.role").value("MEMBER"));

        // Access lost immediately, with the same answer as for a non-member
        perform(get("/api/organizations/{organizationId}", organizationId), member)
            .andExpect(status().isNotFound());
        perform(get(membersUrl(organizationId)), member)
            .andExpect(status().isNotFound());

        perform(post(memberUrl(member) + "/reactivate").with(csrf()), admin)
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andExpect(jsonPath("$.role").value("MEMBER"));

        perform(get("/api/organizations/{organizationId}", organizationId), member)
            .andExpect(status().isOk());
    }

    @Test
    void shouldRejectSuspendingYourself() throws Exception {
        perform(post(memberUrl(admin) + "/suspend").with(csrf()), admin)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("Cannot suspend yourself"));

        assertThat(membership(admin).getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test
    void shouldForbidSuspensionToNonAdministrator() throws Exception {
        perform(post(memberUrl(admin) + "/suspend").with(csrf()), member)
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Organization access denied"));

        assertThat(membership(admin).getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test
    void shouldReportUnknownMemberOnSuspend() throws Exception {
        perform(post(membersUrl(organizationId) + "/" + newUserId + "/suspend").with(csrf()), admin)
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Member not found"));
    }

    @Test
    void shouldRejectSuspensionWithoutCsrfToken() throws Exception {
        perform(post(memberUrl(member) + "/suspend"), admin)
            .andExpect(status().isForbidden());

        assertThat(membership(member).getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test
    void shouldRejectAnonymousReactivation() throws Exception {
        mockMvc.perform(post(memberUrl(member) + "/reactivate").with(csrf()))
            .andExpect(status().isUnauthorized());
    }

    // --- helpers --------------------------------------------------------

    private ResultActions perform(
        org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
        AuthenticatedUser requester
    ) throws Exception {
        return mockMvc.perform(request.with(user(requester)));
    }

    private ResultActions changeRole(AuthenticatedUser requester, AuthenticatedUser target, String role) throws Exception {
        return perform(put(memberUrl(target) + "/role")
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(roleBody(role)), requester);
    }

    private static String roleBody(String role) {
        return """
            { "role": "%s" }
            """.formatted(role);
    }

    private static String membersUrl(UUID organizationId) {
        return "/api/organizations/" + organizationId + "/members";
    }

    private String memberUrl(AuthenticatedUser target) {
        return membersUrl(organizationId) + "/" + target.getUserId().value();
    }

    private OrganizationMembership membership(AuthenticatedUser user) {
        return organizationMembershipRepository
            .findByOrganizationIdAndUserId(OrganizationId.from(organizationId), user.getUserId())
            .orElseThrow();
    }

    private Void demote(OrganizationId orgId, AuthenticatedUser administrator) {
        changeOrganizationMemberRoleUseCase.execute(new ChangeOrganizationMemberRoleCommand(
            orgId, administrator.getUserId(), administrator.getUserId(), OrganizationRole.MEMBER));
        return null;
    }

    /** Starts the tasks at the same time; returns the exceptions they threw. */
    @SafeVarargs
    private static List<Throwable> runConcurrently(Callable<Void>... tasks) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(tasks.length);
        ExecutorService executor = Executors.newFixedThreadPool(tasks.length);
        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (Callable<Void> task : tasks) {
                futures.add(executor.submit(() -> {
                    barrier.await(10, TimeUnit.SECONDS);
                    return task.call();
                }));
            }

            List<Throwable> failures = new ArrayList<>();
            for (Future<Void> future : futures) {
                try {
                    future.get(30, TimeUnit.SECONDS);
                } catch (java.util.concurrent.ExecutionException e) {
                    failures.add(e.getCause());
                }
            }
            return failures;
        } finally {
            executor.shutdownNow();
        }
    }

    private ResultActions addMember(AuthenticatedUser requester, UUID organizationId, String json) throws Exception {
        return mockMvc.perform(post("/api/organizations/{organizationId}/members", organizationId)
            .with(user(requester))
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(json));
    }

    private static String body(UUID userId, String role) {
        return """
            {
                "userId": "%s",
                "role": "%s"
            }
            """.formatted(userId, role);
    }

    private void assertNotMember(UUID userId) {
        assertThat(organizationMembershipRepository.existsByOrganizationIdAndUserId(
            OrganizationId.from(organizationId), UserId.from(userId))).isFalse();
    }

    private AuthenticatedUser newAuthenticatedUser() {
        String email = UUID.randomUUID() + "@acme.com";

        UserId userId = UserId.from(createUserUseCase
            .execute(new CreateUserCommand(email, "John", "Doe", "ABC123456789"))
            .id());

        TestUsers.markEmailVerified(userRepository, userId);

        String hash = userCredentialRepository
            .findPasswordHashByUserId(userId)
            .orElseThrow();

        return new AuthenticatedUser(userId, new Email(email), hash, true);
    }
}
