package com.aiplatform.middleware.infrastructure.adapter.in.web.organization;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.support.TestUsers;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * GET /api/organizations: organizations of the current user.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class MyOrganizationsIntegrationTest {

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
    private UserCredentialRepository userCredentialRepository;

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

    private AuthenticatedUser john;
    private AuthenticatedUser alice;

    @BeforeEach
    void setUp() {
        john = newAuthenticatedUser();
        alice = newAuthenticatedUser();
    }

    @Test
    void shouldListOrganizationsWithRoleOfCurrentUser() throws Exception {
        // Given: John creates Acme (ADMIN) and Alice adds him to Globex (MEMBER)
        UUID acmeId = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Acme", john.getUserId()))
            .id();
        UUID globexId = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Globex", alice.getUserId()))
            .id();
        addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            OrganizationId.from(globexId),
            alice.getUserId(),
            john.getUserId(),
            OrganizationRole.MEMBER
        ));

        // When / Then
        mockMvc.perform(get("/api/organizations").with(user(john)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.organizations.length()").value(2))
            .andExpect(jsonPath("$.organizations[*].id")
                .value(containsInAnyOrder(acmeId.toString(), globexId.toString())))
            .andExpect(jsonPath("$.organizations[?(@.name == 'Acme')].role").value("ADMIN"))
            .andExpect(jsonPath("$.organizations[?(@.name == 'Globex')].role").value("MEMBER"));
    }

    @Test
    void shouldNotListOrganizationsOfOtherUsers() throws Exception {
        // Given: only Alice is member of Initech
        createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Initech", alice.getUserId()));

        // When / Then
        mockMvc.perform(get("/api/organizations").with(user(john)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.organizations").isEmpty());
    }

    @Test
    void shouldNotListSuspendedMembership() throws Exception {
        // Given: John is member of Globex, then suspended
        UUID globexId = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Globex", alice.getUserId()))
            .id();
        addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            OrganizationId.from(globexId),
            alice.getUserId(),
            john.getUserId(),
            OrganizationRole.MEMBER
        ));

        OrganizationMembership membership = organizationMembershipRepository
            .findByOrganizationIdAndUserId(OrganizationId.from(globexId), john.getUserId())
            .orElseThrow();
        membership.suspend(Instant.now());
        organizationMembershipRepository.save(membership);

        // When / Then
        mockMvc.perform(get("/api/organizations").with(user(john)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.organizations").isEmpty());
    }

    @Test
    void shouldRejectAnonymousRequest() throws Exception {
        mockMvc.perform(get("/api/organizations"))
            .andExpect(status().isUnauthorized());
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
