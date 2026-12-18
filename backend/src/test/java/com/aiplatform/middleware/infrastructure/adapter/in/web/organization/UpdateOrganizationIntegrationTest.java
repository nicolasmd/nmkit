package com.aiplatform.middleware.infrastructure.adapter.in.web.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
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
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * PUT /api/organizations/{organizationId}: only active ADMIN members may
 * update; other members get 403 and non-members 404.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class UpdateOrganizationIntegrationTest {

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
    }

    @Test
    void shouldUpdateOrganizationWhenRequesterIsAdministrator() throws Exception {
        update(organizationId.value(), user(admin), "  Acme Corporation  ")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(organizationId.value().toString()))
            .andExpect(jsonPath("$.name").value("Acme Corporation"))
            .andExpect(jsonPath("$.status").value("INACTIVE"))
            .andExpect(jsonPath("$.createdAt").exists())
            .andExpect(jsonPath("$.updatedAt").exists());

        assertThat(persistedName()).isEqualTo("Acme Corporation");
    }

    @Test
    void shouldKeepUpdatedAtWhenNameIsIdentical() throws Exception {
        Organization before = organizationRepository.findById(organizationId).orElseThrow();

        update(organizationId.value(), user(admin), "Acme")
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.name").value("Acme"));

        Organization after = organizationRepository.findById(organizationId).orElseThrow();
        assertThat(after.getUpdatedAt()).isEqualTo(before.getUpdatedAt());
    }

    @Test
    void shouldReturnForbiddenWhenRequesterIsNotAdministrator() throws Exception {
        update(organizationId.value(), user(member), "Hacked")
            .andExpect(status().isForbidden())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.title").value("Organization access denied"));

        assertThat(persistedName()).isEqualTo("Acme");
    }

    @Test
    void shouldReturnNotFoundWhenRequesterIsNotMember() throws Exception {
        update(organizationId.value(), user(outsider), "Hacked")
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Organization not found"));

        assertThat(persistedName()).isEqualTo("Acme");
    }

    @Test
    void shouldReturnNotFoundWhenOrganizationDoesNotExist() throws Exception {
        update(UUID.randomUUID(), user(admin), "Globex")
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.title").value("Organization not found"));
    }

    @Test
    void shouldRejectBlankName() throws Exception {
        update(organizationId.value(), user(admin), "   ")
            .andExpect(status().isBadRequest())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void shouldRejectTooLongName() throws Exception {
        update(organizationId.value(), user(admin), "a".repeat(256))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors[0].field").value("name"));
    }

    @Test
    void shouldReturnBadRequestWhenIdentifierIsNotUuid() throws Exception {
        mockMvc.perform(put("/api/organizations/{organizationId}", "not-a-uuid")
                .with(user(admin))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("Globex")))
            .andExpect(status().isBadRequest());
    }

    @Test
    void shouldRejectRequestWithoutCsrfToken() throws Exception {
        mockMvc.perform(put("/api/organizations/{organizationId}", organizationId.value())
                .with(user(admin))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("Globex")))
            .andExpect(status().isForbidden());

        assertThat(persistedName()).isEqualTo("Acme");
    }

    @Test
    void shouldRejectAnonymousRequest() throws Exception {
        mockMvc.perform(put("/api/organizations/{organizationId}", organizationId.value())
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("Globex")))
            .andExpect(status().isUnauthorized());
    }

    private ResultActions update(UUID id, RequestPostProcessor requester, String name) throws Exception {
        return mockMvc.perform(put("/api/organizations/{organizationId}", id)
            .with(requester)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body(name)));
    }

    private static String body(String name) {
        return """
            { "name": "%s" }
            """.formatted(name);
    }

    private String persistedName() {
        return organizationRepository.findById(organizationId).orElseThrow().getName();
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
