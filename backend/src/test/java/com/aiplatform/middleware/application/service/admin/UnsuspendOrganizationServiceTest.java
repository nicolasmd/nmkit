package com.aiplatform.middleware.application.service.admin;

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

import com.aiplatform.middleware.application.port.in.admin.PlatformAccessDeniedException;
import com.aiplatform.middleware.application.port.in.admin.organization.unsuspend.UnsuspendOrganizationCommand;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationView;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.support.RecordingAuditLog;
import com.aiplatform.middleware.domain.audit.AuditAction;

@ExtendWith(MockitoExtension.class)
class UnsuspendOrganizationServiceTest {

    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant NOW = Instant.parse("2026-01-02T10:00:00Z");

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private UserRepository userRepository;

    private UnsuspendOrganizationService service;
    private final RecordingAuditLog auditLog = new RecordingAuditLog();
    private Organization organization;
    private User requester;
    private UnsuspendOrganizationCommand command;

    @BeforeEach
    void setUp() {
        organization = Organization.create("Acme", CREATED_AT);
        requester = User.create(new Email("admin@acme.com"), "Ada", "Admin", CREATED_AT);
        command = new UnsuspendOrganizationCommand(organization.getId(), requester.getId());

        service = new UnsuspendOrganizationService(
            organizationRepository,
            new PlatformAccessPolicy(userRepository),
            Clock.fixed(NOW, ZoneOffset.UTC),
            auditLog
        );
    }

    @Test
    void shouldChangeStatusAndSave() {
        // Given
        organization.suspend(CREATED_AT);
        givenRequesterIsPlatformAdmin();
        givenOrganizationExists();
        ArgumentCaptor<Organization> captor = ArgumentCaptor.forClass(Organization.class);

        // When
        OrganizationView result = service.execute(command);

        // Then
        verify(organizationRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(OrganizationStatus.ACTIVE);
        assertThat(result.status()).isEqualTo(OrganizationStatus.ACTIVE);
        assertThat(result.updatedAt()).isEqualTo(NOW);
        assertThat(auditLog.single().action()).isEqualTo(AuditAction.ORGANIZATION_UNSUSPENDED);
        assertThat(auditLog.single().actorId()).contains(requester.getId());
        assertThat(auditLog.single().targetId()).isEqualTo(organization.getId().value().toString());
    }

    @Test
    void shouldNotSaveWhenNothingChanges() {
        // Given
        givenRequesterIsPlatformAdmin();
        givenOrganizationExists();

        // When
        OrganizationView result = service.execute(command);

        // Then
        assertThat(result.updatedAt()).isEqualTo(CREATED_AT);
        verify(organizationRepository, never()).save(any());
        assertThat(auditLog.events()).isEmpty();
    }

    @Test
    void shouldRejectRequesterWhoIsNotPlatformAdmin() {
        // Given: an organization ADMIN is not a platform administrator
        when(userRepository.findById(requester.getId())).thenReturn(Optional.of(requester));

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(PlatformAccessDeniedException.class);

        verify(organizationRepository, never()).findById(any());
        verify(organizationRepository, never()).save(any());
        assertThat(auditLog.events()).isEmpty();
    }

    @Test
    void shouldReportNotFoundWhenOrganizationDoesNotExist() {
        // Given
        givenRequesterIsPlatformAdmin();
        when(organizationRepository.findById(organization.getId())).thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationNotFoundException.class);

        verify(organizationRepository, never()).save(any());
    }

    private void givenRequesterIsPlatformAdmin() {
        requester.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, CREATED_AT);
        when(userRepository.findById(requester.getId())).thenReturn(Optional.of(requester));
    }

    private void givenOrganizationExists() {
        when(organizationRepository.findById(organization.getId())).thenReturn(Optional.of(organization));
    }
}
