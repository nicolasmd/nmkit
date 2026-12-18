package com.aiplatform.middleware.infrastructure.adapter.out.persistence.membership;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.aiplatform.middleware.support.TestUsers;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberUseCase;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.create.CreateOrganizationUseCase;
import com.aiplatform.middleware.application.port.in.organization.OrganizationMembershipAlreadyExistsException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserCommand;
import com.aiplatform.middleware.application.port.in.user.create.CreateUserUseCase;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.UserId;

@SpringBootTest
@Testcontainers
public class OrganizationMembershipPersistenceIntegrationTest {

    @Autowired
    private AddOrganizationMemberUseCase addOrganizationMemberUseCase;


    @Autowired

    private UserRepository userRepository;

    @Autowired
    private CreateOrganizationUseCase createOrganizationUseCase;

    @Autowired
    private CreateUserUseCase createUserUseCase;

    @Autowired
    private OrganizationMembershipRepository organizationMembershipRepository;

    @Autowired
    private OrganizationMembershipJpaRepository repository;

    @Autowired
    private OrganizationMembershipMapper mapper;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Container
    static PostgreSQLContainer postgres =
        new PostgreSQLContainer("postgres:17");

    private UUID organizationId;
    private UUID userId;
    private UserId creatorId;

    @BeforeEach
    void setup() {
        // The creator is automatically ADMIN: use a different user as the
        // member to add, otherwise the membership would already exist.
        this.creatorId = UserId.from(createUserUseCase
            .execute(new CreateUserCommand(
                UUID.randomUUID() + "@acme.com",
                "Alice",
                "Creator",
                "ABC123456789"
            ))
            .id());
        TestUsers.markEmailVerified(userRepository, this.creatorId);

        this.organizationId = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Acme", creatorId))
            .id();

        this.userId = createUserUseCase
            .execute(new CreateUserCommand(
                UUID.randomUUID() + "@acme.com",
                "John",
                "Doe",
                "ABC123456789"
            ))
            .id();
    }

    @Test
    void shouldStartApplicationContext() {
    }

    @Test
    void shouldCreateOrganizationMember() {
        // Given
        AddOrganizationMemberCommand command = new AddOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            creatorId,
            UserId.from(userId),
            OrganizationRole.ADMIN
        );

        // When
        OrganizationMemberView result =
            addOrganizationMemberUseCase.execute(command);

        // Then
        assertThat(result.organizationId()).isEqualTo(organizationId);
        assertThat(result.userId()).isEqualTo(userId);
        assertThat(result.role()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(result.status()).isEqualTo(MembershipStatus.ACTIVE);
        assertThat(result.createdAt()).isNotNull();
        assertThat(result.firstName()).isEqualTo("John");
        assertThat(result.lastName()).isEqualTo("Doe");

        OrganizationMembershipJpaEntity persisted = repository
            .findById(new OrganizationMembershipJpaId(organizationId, userId))
            .orElseThrow();

        assertThat(persisted.getId().getOrganizationId()).isEqualTo(organizationId);
        assertThat(persisted.getId().getUserId()).isEqualTo(userId);
        assertThat(persisted.getRole()).isEqualTo("ADMIN");
        assertThat(persisted.getStatus()).isEqualTo("ACTIVE");
        assertThat(persisted.getCreatedAt())
            .isCloseTo(result.createdAt(), within(1, ChronoUnit.MICROS));
        assertThat(persisted.getUpdatedAt())
            .isCloseTo(result.createdAt(), within(1, ChronoUnit.MICROS));
    }

    @Test
    void shouldMapPersistedMembershipBackToDomain() {
        // Given
        addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            creatorId,
            UserId.from(userId),
            OrganizationRole.ADMIN
        ));

        OrganizationMembershipJpaEntity persisted = repository
            .findById(new OrganizationMembershipJpaId(organizationId, userId))
            .orElseThrow();

        // When
        OrganizationMembership membership = mapper.toDomain(persisted);

        // Then
        assertThat(membership.getOrganizationId().value()).isEqualTo(organizationId);
        assertThat(membership.getUserId().value()).isEqualTo(userId);
        assertThat(membership.getRole()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test
    void shouldTellWhetherMembershipExists() {
        OrganizationId orgId = OrganizationId.from(organizationId);
        UserId memberId = UserId.from(userId);

        assertThat(organizationMembershipRepository
            .existsByOrganizationIdAndUserId(orgId, memberId)).isFalse();

        addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            creatorId,
            UserId.from(userId),
            OrganizationRole.ADMIN
        ));

        assertThat(organizationMembershipRepository
            .existsByOrganizationIdAndUserId(orgId, memberId)).isTrue();
    }

    @Test
    void shouldFindMembershipByOrganizationAndUser() {
        OrganizationId orgId = OrganizationId.from(organizationId);
        UserId memberId = UserId.from(userId);

        assertThat(organizationMembershipRepository
            .findByOrganizationIdAndUserId(orgId, memberId)).isEmpty();

        addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            creatorId,
            UserId.from(userId),
            OrganizationRole.MEMBER
        ));

        OrganizationMembership membership = organizationMembershipRepository
            .findByOrganizationIdAndUserId(orgId, memberId)
            .orElseThrow();

        assertThat(membership.getRole()).isEqualTo(OrganizationRole.MEMBER);
        assertThat(membership.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
    }

    @Test
    void shouldFindAllMembershipsOfUser() {
        // Given: the user is member of two organizations
        UUID otherOrganizationId = createOrganizationUseCase
            .execute(new CreateOrganizationCommand("Globex", creatorId))
            .id();

        addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            creatorId,
            UserId.from(userId),
            OrganizationRole.ADMIN
        ));
        addOrganizationMemberUseCase.execute(new AddOrganizationMemberCommand(
            OrganizationId.from(otherOrganizationId),
            creatorId,
            UserId.from(userId),
            OrganizationRole.MEMBER
        ));

        // When
        List<OrganizationMembership> memberships =
            organizationMembershipRepository.findByUserId(UserId.from(userId));

        // Then
        assertThat(memberships)
            .extracting(m -> m.getOrganizationId().value())
            .containsExactlyInAnyOrder(organizationId, otherOrganizationId);
        assertThat(memberships)
            .allMatch(m -> m.getUserId().value().equals(userId));
    }

    @Test
    void shouldReturnNoMembershipForUserWithoutOrganization() {
        assertThat(organizationMembershipRepository.findByUserId(UserId.from(userId)))
            .isEmpty();
    }

    @Test
    void shouldRejectDuplicateMembership() {
        AddOrganizationMemberCommand command = new AddOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            creatorId,
            UserId.from(userId),
            OrganizationRole.ADMIN
        );
        addOrganizationMemberUseCase.execute(command);

        assertThatThrownBy(() -> addOrganizationMemberUseCase.execute(command))
            .isInstanceOf(OrganizationMembershipAlreadyExistsException.class);
    }

    @Test
    void shouldRejectUnknownOrganization() {
        UUID unknownOrganizationId = UUID.randomUUID();

        assertThatThrownBy(() -> addOrganizationMemberUseCase.execute(
            new AddOrganizationMemberCommand(
            OrganizationId.from(unknownOrganizationId),
            creatorId,
            UserId.from(userId),
            OrganizationRole.ADMIN
        )))
            .isInstanceOf(OrganizationNotFoundException.class);

        assertThat(repository.existsById(
            new OrganizationMembershipJpaId(unknownOrganizationId, userId))).isFalse();
    }

    @Test
    void shouldRejectUnknownUser() {
        UUID unknownUserId = UUID.randomUUID();

        assertThatThrownBy(() -> addOrganizationMemberUseCase.execute(
            new AddOrganizationMemberCommand(
            OrganizationId.from(organizationId),
            creatorId,
            UserId.from(unknownUserId),
            OrganizationRole.ADMIN
        )))
            .isInstanceOf(UserNotFoundException.class);

        assertThat(repository.existsById(
            new OrganizationMembershipJpaId(organizationId, unknownUserId))).isFalse();
    }

    @Test
    void shouldListMembershipsOfOrganizationOldestFirst() {
        // Given: memberships with explicit dates around the creator's (now)
        UserId oldMember = UserId.from(userId);
        UserId newMember = newUser();
        OrganizationId orgId = OrganizationId.from(organizationId);

        OrganizationMembership newest = OrganizationMembership.create(
            orgId, newMember, OrganizationRole.MEMBER, Instant.parse("2099-01-01T00:00:00Z"));
        newest.suspend(Instant.parse("2099-01-02T00:00:00Z"));
        organizationMembershipRepository.save(newest);
        organizationMembershipRepository.save(OrganizationMembership.create(
            orgId, oldMember, OrganizationRole.MEMBER, Instant.parse("2020-01-01T00:00:00Z")));

        // When
        List<OrganizationMembership> memberships = organizationMembershipRepository.findByOrganizationId(orgId);

        // Then: suspended members are listed too
        assertThat(memberships)
            .extracting(OrganizationMembership::getUserId)
            .containsExactly(oldMember, creatorId, newMember);
        assertThat(memberships.get(2).getStatus()).isEqualTo(MembershipStatus.SUSPENDED);
    }

    @Test
    void shouldCountOnlyActiveAdministrators() {
        OrganizationId orgId = OrganizationId.from(organizationId);
        // The creator is the only administrator so far
        assertThat(organizationMembershipRepository.countActiveAdministrators(orgId)).isEqualTo(1);

        organizationMembershipRepository.save(OrganizationMembership.create(
            orgId, UserId.from(userId), OrganizationRole.ADMIN, Instant.now()));
        organizationMembershipRepository.save(OrganizationMembership.create(
            orgId, newUser(), OrganizationRole.MEMBER, Instant.now()));
        OrganizationMembership suspendedAdmin = OrganizationMembership.create(
            orgId, newUser(), OrganizationRole.ADMIN, Instant.now());
        suspendedAdmin.suspend(Instant.now());
        organizationMembershipRepository.save(suspendedAdmin);

        assertThat(organizationMembershipRepository.countActiveAdministrators(orgId)).isEqualTo(2);
    }

    private UserId newUser() {
        return UserId.from(createUserUseCase
            .execute(new CreateUserCommand(UUID.randomUUID() + "@acme.com", "Jane", "Roe", "ABC123456789"))
            .id());
    }
}
