package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.support.TestUsers;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminCommand;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminUseCase;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.invitation.create.CreateOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.organization.invitation.create.CreateOrganizationInvitationUseCase;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * /api/admin/organizations: listing, suspension and its effect on the
 * organization's own administrators.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AdminOrganizationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;


    @Autowired

    private UserRepository userRepository;

    @Autowired
    private CreateUserUseCase createUserUseCase;

    @Autowired
    private CreateOrganizationUseCase createOrganizationUseCase;

    @Autowired
    private AddOrganizationMemberUseCase addOrganizationMemberUseCase;

    @Autowired
    private CreateOrganizationInvitationUseCase createOrganizationInvitationUseCase;

    @Autowired
    private BootstrapPlatformAdminUseCase bootstrapPlatformAdminUseCase;

    @Autowired
    private UserCredentialRepository userCredentialRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private OrganizationMembershipRepository organizationMembershipRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Container
    static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:17");

    private AuthenticatedUser platformAdmin;
    private AuthenticatedUser organizationAdmin;
    private AuthenticatedUser member;
    private UUID organizationId;

    @BeforeEach
    void setUp() {
        platformAdmin = newUser(true);
        organizationAdmin = newUser(false);
        member = newUser(false);

        organizationId = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Acme", organizationAdmin.getUserId()))
            .id();

        addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            organizationAdmin.getUserId(),
            member.getUserId(),
            OrganizationRole.MEMBER));
    }

    // ---------- Suspend / unsuspend ----------

    @Test
    void shouldSuspendOrganization() throws Exception {
        action(platformAdmin, "suspend")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(organizationId.toString()))
            .andExpect(jsonPath("$.status").value("SUSPENDED"));

        assertThat(persisted().getStatus()).isEqualTo(OrganizationStatus.SUSPENDED);
    }

    @Test
    void shouldKeepUpdatedAtWhenAlreadySuspended() throws Exception {
        action(platformAdmin, "suspend").andExpect(status().isOk());
        var updatedAt = persisted().getUpdatedAt();

        action(platformAdmin, "suspend")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SUSPENDED"));

        assertThat(persisted().getUpdatedAt()).isEqualTo(updatedAt);
    }

    @Test
    void shouldBlockOrganizationAdministratorWhileSuspended() throws Exception {
        action(platformAdmin, "suspend").andExpect(status().isOk());
        UUID newUserId = newUser(false).getUserId().value();

        mockMvc.perform(put("/api/organizations/{id}", organizationId)
                .with(user(organizationAdmin)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "name": "Renamed" }
                    """))
            .andExpect(status().isForbidden())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Organization suspended"));

        for (String transition : new String[] {"activate", "deactivate"}) {
            mockMvc.perform(post("/api/organizations/{id}/" + transition, organizationId)
                    .with(user(organizationAdmin)).with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Organization suspended"));
        }

        mockMvc.perform(post("/api/organizations/{id}/members", organizationId)
                .with(user(organizationAdmin)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "userId": "%s", "role": "MEMBER" }
                    """.formatted(newUserId)))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.title").value("Organization suspended"));

        Organization organization = persisted();
        assertThat(organization.getName()).isEqualTo("Acme");
        assertThat(organization.getStatus()).isEqualTo(OrganizationStatus.SUSPENDED);
        assertThat(organizationMembershipRepository.existsByOrganizationIdAndUserId(
            OrganizationId.from(organizationId), UserId.from(newUserId))).isFalse();
    }

    @Test
    void shouldStillLetMembersReadSuspendedOrganization() throws Exception {
        action(platformAdmin, "suspend").andExpect(status().isOk());

        mockMvc.perform(get("/api/organizations/{id}", organizationId).with(user(member)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SUSPENDED"));
    }

    @Test
    void shouldUnsuspendToActiveAndRestoreAdministration() throws Exception {
        action(platformAdmin, "suspend").andExpect(status().isOk());

        action(platformAdmin, "unsuspend")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(put("/api/organizations/{id}", organizationId)
                .with(user(organizationAdmin)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "name": "Renamed" }
                    """))
            .andExpect(status().isOk());

        assertThat(persisted().getStatus()).isEqualTo(OrganizationStatus.ACTIVE);
        assertThat(persisted().getName()).isEqualTo("Renamed");
    }

    @Test
    void shouldLeaveOrganizationUnchangedWhenUnsuspendingOrganizationThatIsNotSuspended() throws Exception {
        action(platformAdmin, "unsuspend")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void shouldForbidOrganizationAdministratorToSuspend() throws Exception {
        // ADMIN of the organization, but not of the platform: stopped by the URL guard
        action(organizationAdmin, "suspend").andExpect(status().isForbidden());

        assertThat(persisted().getStatus()).isEqualTo(OrganizationStatus.INACTIVE);
    }

    @Test
    void shouldRecheckPlatformRoleInDatabase() throws Exception {
        // Session claims the admin authority (e.g. opened before a revocation),
        // but the database says otherwise: SessionRevalidationFilter closes the
        // session. PlatformAccessPolicy remains the last guard (unit tested).
        AuthenticatedUser staleSession = withPlatformAdminAuthority(organizationAdmin);

        action(staleSession, "suspend")
            .andExpect(status().isUnauthorized());

        assertThat(persisted().getStatus()).isEqualTo(OrganizationStatus.INACTIVE);
    }

    @Test
    void shouldReturnNotFoundForUnknownOrganization() throws Exception {
        mockMvc.perform(post("/api/admin/organizations/{id}/suspend", UUID.randomUUID())
                .with(user(platformAdmin)).with(csrf()))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Organization not found"));
    }

    @Test
    void shouldRejectSuspensionWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/admin/organizations/{id}/suspend", organizationId)
                .with(user(platformAdmin)))
            .andExpect(status().isForbidden());

        assertThat(persisted().getStatus()).isEqualTo(OrganizationStatus.INACTIVE);
    }

    @Test
    void shouldRejectAnonymousSuspension() throws Exception {
        mockMvc.perform(post("/api/admin/organizations/{id}/suspend", organizationId).with(csrf()))
            .andExpect(status().isUnauthorized());

        assertThat(persisted().getStatus()).isEqualTo(OrganizationStatus.INACTIVE);
    }

    // ---------- List ----------

    @Test
    void shouldListOrganizationsNewestFirst() throws Exception {
        createOrganizationUseCase.execute(new CreateOrganizationCommand("Globex", organizationAdmin.getUserId()));
        createOrganizationUseCase.execute(new CreateOrganizationCommand("Initech", organizationAdmin.getUserId()));

        mockMvc.perform(get("/api/admin/organizations")
                .param("page", "0").param("size", "2")
                .with(user(platformAdmin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.items.length()").value(2))
            .andExpect(jsonPath("$.items[0].name").value("Initech"))
            .andExpect(jsonPath("$.items[1].name").value("Globex"))
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(2))
            .andExpect(jsonPath("$.totalElements").value(organizationRepository.count()))
            .andExpect(jsonPath("$.totalPages").value((organizationRepository.count() + 1) / 2));
    }

    @Test
    void shouldUseDefaultPaging() throws Exception {
        mockMvc.perform(get("/api/admin/organizations").with(user(platformAdmin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.page").value(0))
            .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void shouldRejectInvalidPaging() throws Exception {
        for (String[] paging : new String[][] {{"-1", "20"}, {"0", "0"}, {"0", "101"}}) {
            mockMvc.perform(get("/api/admin/organizations")
                    .param("page", paging[0]).param("size", paging[1])
                    .with(user(platformAdmin)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }
    }

    @Test
    void shouldForbidListingToRegularUser() throws Exception {
        mockMvc.perform(get("/api/admin/organizations").with(user(organizationAdmin)))
            .andExpect(status().isForbidden());
    }

    // ---------- Detail ----------

    @Test
    void shouldShowOrganizationWithMembersAndPendingInvitations() throws Exception {
        User suspendedMember = userRepository.findById(member.getUserId()).orElseThrow();
        suspendedMember.suspend(java.time.Instant.now());
        userRepository.save(suspendedMember);
        createOrganizationInvitationUseCase.execute(new CreateOrganizationInvitationCommand(
            OrganizationId.from(organizationId), organizationAdmin.getUserId(),
            "guest@globex.com", OrganizationRole.ADMIN));

        mockMvc.perform(get("/api/admin/organizations/{id}", organizationId).with(user(platformAdmin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.organization.id").value(organizationId.toString()))
            .andExpect(jsonPath("$.organization.name").value("Acme"))
            .andExpect(jsonPath("$.organization.status").value("INACTIVE"))
            .andExpect(jsonPath("$.members.length()").value(2))
            .andExpect(jsonPath("$.members[0].userId").value(organizationAdmin.getUserId().value().toString()))
            .andExpect(jsonPath("$.members[0].role").value("ADMIN"))
            .andExpect(jsonPath("$.members[0].userStatus").value("ACTIVE"))
            .andExpect(jsonPath("$.members[1].email").value(member.getEmail().value()))
            .andExpect(jsonPath("$.members[1].role").value("MEMBER"))
            .andExpect(jsonPath("$.members[1].membershipStatus").value("ACTIVE"))
            .andExpect(jsonPath("$.members[1].userStatus").value("SUSPENDED"))
            .andExpect(jsonPath("$.members[1].platformAdmin").value(false))
            .andExpect(jsonPath("$.pendingInvitations.length()").value(1))
            .andExpect(jsonPath("$.pendingInvitations[0].email").value("guest@globex.com"))
            .andExpect(jsonPath("$.pendingInvitations[0].role").value("ADMIN"))
            .andExpect(jsonPath("$.pendingInvitations[0].expired").value(false));
    }

    @Test
    void shouldShowSuspendedOrganization() throws Exception {
        action(platformAdmin, "suspend").andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/organizations/{id}", organizationId).with(user(platformAdmin)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.organization.status").value("SUSPENDED"));
    }

    @Test
    void shouldForbidDetailToOrganizationAdministrator() throws Exception {
        mockMvc.perform(get("/api/admin/organizations/{id}", organizationId).with(user(organizationAdmin)))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldReturnNotFoundForDetailOfUnknownOrganization() throws Exception {
        mockMvc.perform(get("/api/admin/organizations/{id}", UUID.randomUUID()).with(user(platformAdmin)))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void shouldRejectInvalidOrganizationIdentifierInDetail() throws Exception {
        mockMvc.perform(get("/api/admin/organizations/not-a-uuid").with(user(platformAdmin)))
            .andExpect(status().isBadRequest());
    }

    // ---------- Helpers ----------

    private ResultActions action(AuthenticatedUser requester, String action) throws Exception {
        return mockMvc.perform(post("/api/admin/organizations/{id}/" + action, organizationId)
            .with(user(requester))
            .with(csrf()));
    }

    private Organization persisted() {
        return organizationRepository.findById(OrganizationId.from(organizationId)).orElseThrow();
    }

    private AuthenticatedUser newUser(boolean platformAdministrator) {
        String email = UUID.randomUUID() + "@acme.com";

        UserId userId = UserId.from(createUserUseCase
            .execute(new CreateUserCommand(email, "John", "Doe", "ABC123456789"))
            .id());

        TestUsers.markEmailVerified(userRepository, userId);

        if (platformAdministrator) {
            bootstrapPlatformAdminUseCase.execute(new BootstrapPlatformAdminCommand(email));
        }

        String hash = userCredentialRepository.findPasswordHashByUserId(userId).orElseThrow();
        return new AuthenticatedUser(userId, new Email(email), hash, true, platformAdministrator);
    }

    private static AuthenticatedUser withPlatformAdminAuthority(AuthenticatedUser user) {
        return new AuthenticatedUser(user.getUserId(), user.getEmail(), user.getPassword(), true, true);
    }
}
