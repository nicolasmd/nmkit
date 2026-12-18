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

import com.aiplatform.middleware.application.port.in.organization.deactivate.DeactivateOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.in.organization.OrganizationAccessDeniedException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationSuspendedException;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
class DeactivateOrganizationServiceTest {

    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant ACTIVATED_AT = Instant.parse("2026-01-01T12:00:00Z");
    private static final Instant NOW = Instant.parse("2026-01-02T15:30:00Z");

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrganizationMembershipRepository organizationMembershipRepository;

    private Organization organization;
    private OrganizationId organizationId;
    private UserId requesterId;
    private DeactivateOrganizationCommand command;
    private DeactivateOrganizationService service;

    @BeforeEach
    void setup() {
        // Start from an ACTIVE organization (they are created INACTIVE)
        this.organization = Organization.create("Acme", CREATED_AT);
        this.organization.activate(ACTIVATED_AT);
        this.organizationId = organization.getId();
        this.requesterId = UserId.generate();
        this.command = new DeactivateOrganizationCommand(organizationId, requesterId);

        this.service = new DeactivateOrganizationService(
            organizationRepository,
            new OrganizationAccessPolicy(organizationMembershipRepository, organizationRepository),
            Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    @Test
    void shouldDeactivateAndSaveOrganization() {
        // Given
        givenMembership(membership(OrganizationRole.ADMIN));
        givenOrganizationExists();
        ArgumentCaptor<Organization> captor = ArgumentCaptor.forClass(Organization.class);

        // When
        OrganizationView result = service.execute(command);

        // Then: the deactivated organization is persisted
        verify(organizationRepository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(organizationId);
        assertThat(captor.getValue().getStatus()).isEqualTo(OrganizationStatus.INACTIVE);

        // And the result reflects the new state
        assertThat(result.id()).isEqualTo(organizationId.value());
        assertThat(result.status()).isEqualTo(OrganizationStatus.INACTIVE);
        assertThat(result.createdAt()).isEqualTo(CREATED_AT);
        assertThat(result.updatedAt()).isEqualTo(NOW);
    }

    @Test
    void shouldNotSaveWhenOrganizationIsAlreadyInactive() {
        // Given
        organization.deactivate(ACTIVATED_AT);
        givenMembership(membership(OrganizationRole.ADMIN));
        givenOrganizationExists();

        // When
        OrganizationView result = service.execute(command);

        // Then: nothing changed, nothing written
        assertThat(result.status()).isEqualTo(OrganizationStatus.INACTIVE);
        assertThat(result.updatedAt()).isEqualTo(ACTIVATED_AT);
        verify(organizationRepository, never()).save(any());
    }

    @Test
    void shouldRejectActiveMemberWhoIsNotAdministrator() {
        // Given
        givenMembership(membership(OrganizationRole.MEMBER));

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationAccessDeniedException.class);

        verify(organizationRepository, never()).findById(any());
        verify(organizationRepository, never()).save(any());
    }

    @Test
    void shouldReportNotFoundWhenRequesterIsNotMember() {
        // Given
        when(organizationMembershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationNotFoundException.class);

        verify(organizationRepository, never()).findById(any());
        verify(organizationRepository, never()).save(any());
    }

    @Test
    void shouldReportNotFoundWhenMembershipIsSuspended() {
        // Given
        OrganizationMembership suspended = membership(OrganizationRole.ADMIN);
        suspended.suspend(CREATED_AT.plusSeconds(60));
        givenMembership(suspended);

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationNotFoundException.class);

        verify(organizationRepository, never()).findById(any());
        verify(organizationRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenOrganizationDoesNotExist() {
        // Given
        givenMembership(membership(OrganizationRole.ADMIN));
        when(organizationRepository.findById(organizationId))
            .thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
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
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationSuspendedException.class);

        assertThat(organization.getStatus()).isEqualTo(OrganizationStatus.SUSPENDED);
        verify(organizationRepository, never()).save(any());
    }

    private OrganizationMembership membership(OrganizationRole role) {
        return OrganizationMembership.create(organizationId, requesterId, role, CREATED_AT);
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
