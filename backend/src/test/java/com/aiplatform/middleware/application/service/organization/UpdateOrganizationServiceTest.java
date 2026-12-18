package com.aiplatform.middleware.application.service.organization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.organization.OrganizationAccessDeniedException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationSuspendedException;
import com.aiplatform.middleware.application.port.in.organization.update.UpdateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
class UpdateOrganizationServiceTest {

    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-01-02T15:30:00Z");

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrganizationMembershipRepository organizationMembershipRepository;

    private Organization organization;
    private OrganizationId organizationId;
    private UserId requesterId;
    private UpdateOrganizationService service;

    @BeforeEach
    void setup() {
        this.organization = Organization.create("Acme", CREATED_AT);
        this.organizationId = organization.getId();
        this.requesterId = UserId.generate();

        this.service = new UpdateOrganizationService(
            organizationRepository,
            new OrganizationAccessPolicy(organizationMembershipRepository, organizationRepository),
            Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void shouldUpdateAndSaveOrganization() {
        // Given
        givenMembership(activeMembership());
        givenOrganizationExists();
        ArgumentCaptor<Organization> captor = ArgumentCaptor.forClass(Organization.class);

        // When
        OrganizationView result = service.execute(command("New Acme"));

        // Then: the updated organization is persisted
        verify(organizationRepository).save(captor.capture());
        Organization saved = captor.getValue();
        assertThat(saved.getId()).isEqualTo(organizationId);
        assertThat(saved.getName()).isEqualTo("New Acme");

        // And the result reflects the new state
        assertThat(result.id()).isEqualTo(organizationId.value());
        assertThat(result.name()).isEqualTo("New Acme");
        assertThat(result.status()).isEqualTo(OrganizationStatus.INACTIVE);
    }

    @Test
    void shouldSetUpdatedAtFromClockAndKeepCreatedAt() {
        // Given
        givenMembership(activeMembership());
        givenOrganizationExists();

        // When
        OrganizationView result = service.execute(command("New Acme"));

        // Then
        assertThat(result.updatedAt()).isEqualTo(NOW);
        assertThat(result.createdAt()).isEqualTo(CREATED_AT);
    }

    @Test
    void shouldTrimNewName() {
        // Given
        givenMembership(activeMembership());
        givenOrganizationExists();

        // When
        OrganizationView result = service.execute(command("  New Acme  "));

        // Then: normalization is done by the domain
        assertThat(result.name()).isEqualTo("New Acme");
    }

    @Test
    void shouldNotChangeUpdatedAtWhenNameIsIdentical() {
        // Given
        givenMembership(activeMembership());
        givenOrganizationExists();

        // When
        OrganizationView result = service.execute(command("Acme"));

        // Then: the domain ignores a no-op update, and nothing is written
        assertThat(result.name()).isEqualTo("Acme");
        assertThat(result.updatedAt()).isEqualTo(CREATED_AT);
        verify(organizationRepository, never()).save(any());
    }

    @Test
    void shouldRejectActiveMemberWhoIsNotAdministrator() {
        // Given
        givenMembership(membership(OrganizationRole.MEMBER));

        // When / Then: the member knows the organization exists -> 403, not 404
        assertThatThrownBy(() -> service.execute(command("New Acme")))
            .isInstanceOf(OrganizationAccessDeniedException.class);

        verify(organizationRepository, never()).findById(any());
        verify(organizationRepository, never()).save(any());
    }

    @Test
    void shouldRejectBlankNameWithoutSaving() {
        // Given
        givenMembership(activeMembership());
        givenOrganizationExists();

        // When / Then
        assertThatThrownBy(() -> service.execute(command("   ")))
            .isInstanceOf(IllegalArgumentException.class);

        verify(organizationRepository, never()).save(any());
    }

    @Test
    void shouldReportNotFoundWhenRequesterIsNotMember() {
        // Given
        when(organizationMembershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> service.execute(command("New Acme")))
            .isInstanceOf(OrganizationNotFoundException.class);

        // The organization is neither loaded nor modified
        verify(organizationRepository, never()).findById(any());
        verify(organizationRepository, never()).save(any());
    }

    @Test
    void shouldReportNotFoundWhenMembershipIsSuspended() {
        // Given
        OrganizationMembership suspended = activeMembership();
        suspended.suspend(CREATED_AT.plusSeconds(60));
        givenMembership(suspended);

        // When / Then
        assertThatThrownBy(() -> service.execute(command("New Acme")))
            .isInstanceOf(OrganizationNotFoundException.class);

        verify(organizationRepository, never()).findById(any());
        verify(organizationRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenOrganizationDoesNotExist() {
        // Given
        givenMembership(activeMembership());
        when(organizationRepository.findById(organizationId))
            .thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> service.execute(command("New Acme")))
            .isInstanceOf(OrganizationNotFoundException.class)
            .hasMessageContaining(organizationId.value().toString());

        verify(organizationRepository, never()).save(any());
    }

    @Test
    void shouldRejectWhenOrganizationIsSuspended() {
        // Given
        organization.suspend(CREATED_AT);
        givenMembership(membership(OrganizationRole.ADMIN));
        givenOrganizationExists();

        // When / Then
        assertThatThrownBy(() -> service.execute(command("New Acme")))
            .isInstanceOf(OrganizationSuspendedException.class);

        assertThat(organization.getStatus()).isEqualTo(OrganizationStatus.SUSPENDED);
        verify(organizationRepository, never()).save(any());
    }

    private UpdateOrganizationCommand command(String name) {
        return new UpdateOrganizationCommand(organizationId, requesterId, name);
    }

    private OrganizationMembership activeMembership() {
        return membership(OrganizationRole.ADMIN);
    }

    private OrganizationMembership membership(OrganizationRole role) {
        return OrganizationMembership.create(
            organizationId,
            requesterId,
            role,
            CREATED_AT
        );
    }

    private void givenMembership(OrganizationMembership membership) {
        when(organizationMembershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.of(membership));
    }

    private void givenOrganizationExists() {
        when(organizationRepository.findById(organizationId))
            .thenReturn(Optional.of(organization));
    }
}
