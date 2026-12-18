package com.aiplatform.middleware.infrastructure.adapter.in.web.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.support.TestUsers;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * POST /api/organizations and GET /api/organizations/{organizationId}.
 * The controller reads the user id from the session, so the requests use a
 * real AuthenticatedUser (not @WithMockUser).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class OrganizationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;


    @Autowired

    private UserRepository userRepository;

    @Autowired
    private CreateOrganizationUseCase createOrganizationUseCase;

    @Autowired
    private CreateUserUseCase createUserUseCase;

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

    private AuthenticatedUser member;
    private AuthenticatedUser outsider;
    private OrganizationView organization;

    @BeforeEach
    void setUp() {
        member = newAuthenticatedUser();
        outsider = newAuthenticatedUser();

        // The creator becomes ADMIN member of the organization
        organization = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Acme", member.getUserId()));
    }

    // ---------- GET /api/organizations/{organizationId} ----------

    @Test
    void shouldReturnOrganizationToMember() throws Exception {
        mockMvc.perform(get("/api/organizations/{organizationId}", organization.id())
                .with(user(member)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(organization.id().toString()))
            .andExpect(jsonPath("$.name").value("Acme"))
            .andExpect(jsonPath("$.status").value("INACTIVE"))
            .andExpect(jsonPath("$.createdAt").exists());
    }

    @Test
    void shouldReturnNotFoundToNonMember() throws Exception {
        mockMvc.perform(get("/api/organizations/{organizationId}", organization.id())
                .with(user(outsider)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Organization not found"));
    }

    @Test
    void shouldReturnNotFoundWhenOrganizationDoesNotExist() throws Exception {
        mockMvc.perform(get("/api/organizations/{organizationId}", UUID.randomUUID())
                .with(user(member)))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Organization not found"));
    }

    @Test
    void shouldReturnBadRequestWhenIdentifierIsNotUuid() throws Exception {
        mockMvc.perform(get("/api/organizations/{organizationId}", "not-a-uuid")
                .with(user(member)))
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void shouldRejectAnonymousRequest() throws Exception {
        mockMvc.perform(get("/api/organizations/{organizationId}", organization.id()))
            .andExpect(status().isUnauthorized());
    }

    // ---------- POST /api/organizations ----------

    @Test
    void shouldCreateOrganizationWithCurrentUserAsAdministrator() throws Exception {
        String response = mockMvc.perform(post("/api/organizations")
                .with(user(outsider))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    { "name": "Globex" }
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Globex"))
            .andReturn()
            .getResponse()
            .getContentAsString();

        UUID createdId = UUID.fromString(
            JsonPath.read(response, "$.id")
        );

        assertThat(organizationMembershipRepository
            .findByOrganizationIdAndUserId(OrganizationId.from(createdId), outsider.getUserId())
            .orElseThrow()
            .getRole())
            .isEqualTo(OrganizationRole.ADMIN);

        // ...and the creator can now read it
        mockMvc.perform(get("/api/organizations/{organizationId}", createdId)
                .with(user(outsider)))
            .andExpect(status().isOk());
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
