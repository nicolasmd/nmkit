package com.aiplatform.middleware.infrastructure.adapter.out.persistence.organization;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;

import com.aiplatform.middleware.support.TestUsers;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

@SpringBootTest
@Testcontainers
class OrganizationPersistenceIntegrationTest {

    @Autowired
    private CreateOrganizationUseCase createOrganizationUseCase;


    @Autowired

    private UserRepository userRepository;

    @Autowired
    private OrganizationJpaRepository organizationJpaRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private CreateUserUseCase createUserUseCase;

    @Autowired
    private OrganizationMembershipRepository organizationMembershipRepository;

    private UserId creatorId;

    @BeforeEach
    void setUp() {
        // The creator becomes ADMIN member: it must be a real user (foreign key).
        creatorId = UserId.from(createUserUseCase
            .execute(new CreateUserCommand(
                UUID.randomUUID() + "@acme.com",
                "John",
                "Doe",
                "ABC123456789"
            ))
            .id());
        TestUsers.markEmailVerified(userRepository, creatorId);
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Container
    static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:17");

    @Test
    void shouldStartApplicationContext() {
    }

    @Test
    void shouldCreateOrganization() {
        // Given
        CreateOrganizationCommand command =
            new CreateOrganizationCommand("Acme", creatorId);

        // When
        OrganizationView result =
            createOrganizationUseCase.execute(command);

        // Then
        assertThat(result.id()).isNotNull();
        assertThat(result.name()).isEqualTo("Acme");
        assertThat(result.status().name()).isEqualTo("INACTIVE");
        assertThat(result.createdAt()).isNotNull();

        OrganizationJpaEntity persistedOrganization =
            organizationJpaRepository.findById(result.id())
                .orElseThrow();

        assertThat(persistedOrganization.getId()).isEqualTo(result.id());
        assertThat(persistedOrganization.getName()).isEqualTo("Acme");
        assertThat(persistedOrganization.getStatus()).isEqualTo("INACTIVE");
        assertThat(persistedOrganization.getCreatedAt())
            .isCloseTo(result.createdAt(), within(1, ChronoUnit.MICROS));

        assertThat(persistedOrganization.getUpdatedAt())
            .isCloseTo(result.createdAt(), within(1, ChronoUnit.MICROS));
    }

    @Test
    void shouldPersistCreatorAsAdministrator() {
        // When
        OrganizationView result = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Acme", creatorId));

        // Then
        OrganizationMembership membership = organizationMembershipRepository
            .findByOrganizationIdAndUserId(OrganizationId.from(result.id()), creatorId)
            .orElseThrow();

        assertThat(membership.getRole()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(membership.isActive()).isTrue();
    }

    @Test
    void shouldReturnTrueWhenOrganizationExists() {
        // Given
        OrganizationView result =
            createOrganizationUseCase.execute(new CreateOrganizationCommand("Existing", creatorId));

        // When
        boolean exists =
            organizationRepository.existsById(OrganizationId.from(result.id()));

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    void shouldFindAllOrganizationsByIds() {
        // Given
        OrganizationView acme = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Acme", creatorId));
        OrganizationView globex = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Globex", creatorId));

        // When: an unknown id is simply ignored
        List<Organization> organizations = organizationRepository.findAllByIds(List.of(
            OrganizationId.from(acme.id()),
            OrganizationId.from(globex.id()),
            OrganizationId.generate()
        ));

        // Then
        assertThat(organizations)
            .extracting(Organization::getName)
            .containsExactlyInAnyOrder("Acme", "Globex");
    }

    @Test
    void shouldReturnEmptyListWhenNoIdsGiven() {
        assertThat(organizationRepository.findAllByIds(List.of())).isEmpty();
    }

    @Test
    void shouldReturnFalseWhenOrganizationDoesNotExist() {
        // When
        boolean exists =
            organizationRepository.existsById(OrganizationId.generate());

        // Then
        assertThat(exists).isFalse();
    }
}
