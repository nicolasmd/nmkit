package com.aiplatform.middleware.infrastructure.adapter.in.web.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.support.TestUsers;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.port.in.organization.activate.ActivateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.activate.ActivateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * POST /api/organizations/{organizationId}/deactivate: only active ADMIN members
 * may deactivate; other members get 403 and non-members 404.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class DeactivateOrganizationIntegrationTest {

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
    private ActivateOrganizationUseCase activateOrganizationUseCase;

    @Autowired
    private UserCredentialRepository userCredentialRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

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
    private OrganizationId organizationId;

    @BeforeEach
    void setUp() {
        admin = newAuthenticatedUser();
        member = newAuthenticatedUser();
        outsider = newAuthenticatedUser();

        // The creator becomes ADMIN
        organizationId = OrganizationId.from(createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Acme", admin.getUserId()))
            .id());

        addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            organizationId,
            admin.getUserId(),
            member.getUserId(),
            OrganizationRole.MEMBER
        ));

        // Start from an ACTIVE organization (they are created INACTIVE)
        activateOrganizationUseCase.execute(
            new ActivateOrganizationCommand(organizationId, admin.getUserId()));
    }

    @Test
    void shouldDeactivateOrganizationWhenRequesterIsAdministrator() throws Exception {
        deactivate(organizationId.value(), user(admin))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(organizationId.value().toString()))
            .andExpect(jsonPath("$.name").value("Acme"))
            .andExpect(jsonPath("$.status").value("INACTIVE"))
            .andExpect(jsonPath("$.createdAt").exists())
            .andExpect(jsonPath("$.updatedAt").exists());

        assertThat(persisted().getStatus()).isEqualTo(OrganizationStatus.INACTIVE);
    }

    @Test
    void shouldKeepUpdatedAtWhenAlreadyInactive() throws Exception {
        deactivate(organizationId.value(), user(admin)).andExpect(status().isOk());
        Instant updatedAt = persisted().getUpdatedAt();

        deactivate(organizationId.value(), user(admin))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INACTIVE"));

        assertThat(persisted().getUpdatedAt()).isEqualTo(updatedAt);
    }

    @Test
    void shouldBeAbleToActivateAgainAfterDeactivation() throws Exception {
        deactivate(organizationId.value(), user(admin)).andExpect(status().isOk());

        mockMvc.perform(post("/api/organizations/{organizationId}/activate", organizationId.value())
                .with(user(admin))
                .with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void shouldReturnForbiddenWhenRequesterIsNotAdministrator() throws Exception {
        deactivate(organizationId.value(), user(member))
            .andExpect(status().isForbidden())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Organization access denied"));

        assertThat(persisted().getStatus()).isEqualTo(OrganizationStatus.ACTIVE);
    }

    @Test
    void shouldReturnNotFoundWhenRequesterIsNotMember() throws Exception {
        deactivate(organizationId.value(), user(outsider))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Organization not found"));

        assertThat(persisted().getStatus()).isEqualTo(OrganizationStatus.ACTIVE);
    }

    @Test
    void shouldReturnNotFoundWhenOrganizationDoesNotExist() throws Exception {
        deactivate(UUID.randomUUID(), user(admin))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Organization not found"));
    }

    @Test
    void shouldReturnBadRequestWhenIdentifierIsNotUuid() throws Exception {
        mockMvc.perform(post("/api/organizations/{organizationId}/deactivate", "not-a-uuid")
                .with(user(admin))
                .with(csrf()))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectRequestWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/organizations/{organizationId}/deactivate", organizationId.value())
                .with(user(admin)))
            .andExpect(status().isForbidden());

        assertThat(persisted().getStatus()).isEqualTo(OrganizationStatus.ACTIVE);
    }

    @Test
    void shouldRejectAnonymousRequest() throws Exception {
        mockMvc.perform(post("/api/organizations/{organizationId}/deactivate", organizationId.value())
                .with(csrf()))
            .andExpect(status().isUnauthorized());
    }

    private ResultActions deactivate(UUID id, RequestPostProcessor requester) throws Exception {
        return mockMvc.perform(post("/api/organizations/{organizationId}/deactivate", id)
            .with(requester)
            .with(csrf()));
    }

    private Organization persisted() {
        return organizationRepository.findById(organizationId).orElseThrow();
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
