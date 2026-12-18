package com.aiplatform.middleware.infrastructure.adapter.in.web.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminCommand;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminResult;
import com.aiplatform.middleware.application.port.in.admin.bootstrap.BootstrapPlatformAdminUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.user.UserCredentialRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.infrastructure.adapter.out.security.AuthenticatedUser;

/**
 * URL guard on /api/admin/**: anonymous → 401, regular user → 403,
 * platform administrator → passes the guard. The URL is not mapped, so an
 * administrator gets 404 (the request reached Spring MVC).
 * Also checks the platform role end to end: bootstrap → database → authorities.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class AdminSecurityIntegrationTest {

    // Not mapped: the guard is tested on its own, before any admin use case
    private static final String ADMIN_URL = "/api/admin/unmapped";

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
    private UserDetailsService userDetailsService;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Container
    static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:17");

    private String email;
    private UserId userId;

    @BeforeEach
    void setUp() {
        email = UUID.randomUUID() + "@acme.com";
        userId = UserId.from(createUserUseCase
            .execute(new CreateUserCommand(email, "Ada", "Admin", "ABC123456789"))
            .id());
    }

    @Test
    void shouldRejectAnonymousRequest() throws Exception {
        mockMvc.perform(get(ADMIN_URL))
            .andExpect(status().isUnauthorized())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void shouldForbidRegularUser() throws Exception {
        mockMvc.perform(get(ADMIN_URL).with(user(principal(false))))
            .andExpect(status().isForbidden())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void shouldForbidRegularUserOnWriteRequests() throws Exception {
        mockMvc.perform(post(ADMIN_URL).with(user(principal(false))).with(csrf()))
            .andExpect(status().isForbidden());
    }

    @Test
    void shouldLetPlatformAdministratorThroughTheGuard() throws Exception {
        // The role must be in the database too: otherwise the session is closed (SessionRevalidationFilter)
        bootstrapPlatformAdminUseCase.execute(new BootstrapPlatformAdminCommand(email));

        mockMvc.perform(get(ADMIN_URL).with(user(principal(true))))
            .andExpect(status().isNotFound());
    }

    @Test
    void shouldCloseASessionWhoseAdminAuthorityNoLongerMatchesTheDatabase() throws Exception {
        // Opened before a revocation: the session is closed, the request continues anonymously
        mockMvc.perform(get(ADMIN_URL).with(user(principal(true))))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldPersistPlatformRoleAndExposeItAsAuthority() {
        assertThat(userDetailsService.loadUserByUsername(email).getAuthorities()).isEmpty();

        BootstrapPlatformAdminResult result =
            bootstrapPlatformAdminUseCase.execute(new BootstrapPlatformAdminCommand(email));

        assertThat(result).isEqualTo(BootstrapPlatformAdminResult.PROMOTED);
        assertThat(userRepository.findById(userId).orElseThrow().isPlatformAdmin()).isTrue();
        assertThat(userDetailsService.loadUserByUsername(email).getAuthorities())
            .extracting(GrantedAuthority::getAuthority)
            .containsExactly(AuthenticatedUser.PLATFORM_ADMIN_AUTHORITY);

        // Idempotent
        assertThat(bootstrapPlatformAdminUseCase.execute(new BootstrapPlatformAdminCommand(email)))
            .isEqualTo(BootstrapPlatformAdminResult.ALREADY_ADMIN);
    }

    private AuthenticatedUser principal(boolean platformAdmin) {
        String hash = userCredentialRepository.findPasswordHashByUserId(userId).orElseThrow();
        return new AuthenticatedUser(userId, new Email(email), hash, true, platformAdmin);
    }
}
