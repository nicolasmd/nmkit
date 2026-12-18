package com.aiplatform.middleware.application.service.membership;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.organization.member.add.AddOrganizationMemberCommand;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.in.organization.OrganizationAccessDeniedException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationMembershipAlreadyExistsException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationSuspendedException;
import com.aiplatform.middleware.application.port.in.user.UserNotFoundException;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.application.port.in.user.EmailNotVerifiedException;
import com.aiplatform.middleware.application.service.organization.OrganizationAccessPolicy;
import com.aiplatform.middleware.application.service.user.EmailVerificationPolicy;
import com.aiplatform.middleware.support.TestUsers;
import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;

@ExtendWith(MockitoExtension.class)
public class AddOrganizationMemberServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    @Mock
    private OrganizationMembershipRepository organizationMembershipRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private EmailVerificationPolicy emailVerificationPolicy;

    private Organization organization;

    private AddOrganizationMemberService service;
    private OrganizationId organizationId;
    private UserId requesterId;
    private UserId userId;
    private AddOrganizationMemberCommand command;
    private User userToAdd;

    @BeforeEach
    void setup() {
        this.organization = Organization.create("Acme", NOW);
        this.organizationId = organization.getId();
        this.requesterId = UserId.generate();
        this.userToAdd = TestUsers.user("jane@acme.com");
        this.userId = userToAdd.getId();
        this.command = new AddOrganizationMemberCommand(
            organizationId,
            requesterId,
            userId,
            OrganizationRole.MEMBER
        );

        this.service = new AddOrganizationMemberService(
            new OrganizationAccessPolicy(organizationMembershipRepository, organizationRepository),
            emailVerificationPolicy,
            userRepository,
            organizationMembershipRepository,
            Clock.fixed(NOW, ZoneId.of("Europe/Paris"))
        );
    }

    @Test
    void shouldRejectRequesterWithUnverifiedEmailBeforeAnyLookup() {
        doThrow(new EmailNotVerifiedException(requesterId))
            .when(emailVerificationPolicy).requireVerified(requesterId);

        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(EmailNotVerifiedException.class);

        verify(organizationMembershipRepository, never()).save(any());
        org.mockito.Mockito.verifyNoInteractions(organizationRepository, userRepository);
    }

    @Test
    void shouldSaveOrganizationMemberInRepository() {
        // Given
        givenRequesterRole(OrganizationRole.ADMIN);
        when(userRepository.findById(userId)).thenReturn(Optional.of(userToAdd));
        ArgumentCaptor<OrganizationMembership> captor =
            ArgumentCaptor.forClass(OrganizationMembership.class);

        // When
        OrganizationMemberView result = service.execute(command);

        // Then
        verify(organizationMembershipRepository).save(captor.capture());
        OrganizationMembership saved = captor.getValue();

        assertThat(saved.getOrganizationId()).isEqualTo(organizationId);
        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getRole()).isEqualTo(OrganizationRole.MEMBER);
        assertThat(saved.getStatus()).isEqualTo(MembershipStatus.ACTIVE);
        assertThat(saved.getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getUpdatedAt()).isEqualTo(NOW);

        assertThat(result.organizationId()).isEqualTo(organizationId.value());
        assertThat(result.userId()).isEqualTo(userId.value());
        assertThat(result.role()).isEqualTo(OrganizationRole.MEMBER);
        assertThat(result.status()).isEqualTo(MembershipStatus.ACTIVE);
        assertThat(result.createdAt()).isEqualTo(NOW);
        assertThat(result.email()).isEqualTo("jane@acme.com");
        assertThat(result.firstName()).isEqualTo(userToAdd.getFirstName());
    }

    @Test
    void shouldPropagateExceptionWhenSaveFails() {
        // Given
        givenRequesterRole(OrganizationRole.ADMIN);
        when(userRepository.findById(userId)).thenReturn(Optional.of(userToAdd));
        doThrow(new RuntimeException("Database error"))
            .when(organizationMembershipRepository)
            .save(any(OrganizationMembership.class));

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("Database error");
    }

    @Test
    void shouldRejectRequesterWhoIsNotAdministrator() {
        // Given
        givenRequesterRole(OrganizationRole.MEMBER);

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationAccessDeniedException.class);

        verify(userRepository, never()).findById(any());
        verify(organizationMembershipRepository, never()).save(any());
    }

    @Test
    void shouldReportNotFoundWhenRequesterIsNotMember() {
        // Given: also covers an unknown organization (nobody is member of it)
        when(organizationMembershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationNotFoundException.class)
            .hasMessageContaining("Organization not found");

        verify(organizationMembershipRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenUserNotFound() {
        // Given
        givenRequesterRole(OrganizationRole.ADMIN);
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(UserNotFoundException.class)
            .hasMessageContaining("User Id not found");

        verify(organizationMembershipRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenMembershipAlreadyExists() {
        // Given
        givenRequesterRole(OrganizationRole.ADMIN);
        when(userRepository.findById(userId)).thenReturn(Optional.of(userToAdd));
        when(organizationMembershipRepository.existsByOrganizationIdAndUserId(organizationId, userId))
            .thenReturn(true);

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationMembershipAlreadyExistsException.class)
            .hasMessageContaining("is already a member");

        verify(organizationMembershipRepository, never()).save(any());
    }

    @Test
    void shouldRejectWhenOrganizationIsSuspended() {
        // Given
        organization.suspend(NOW);
        givenRequesterRole(OrganizationRole.ADMIN);

        // When / Then
        assertThatThrownBy(() -> service.execute(command))
            .isInstanceOf(OrganizationSuspendedException.class);

        verify(userRepository, never()).findById(any());
        verify(organizationMembershipRepository, never()).save(any());
    }

    private void givenRequesterRole(OrganizationRole role) {
        when(organizationMembershipRepository.findByOrganizationIdAndUserId(organizationId, requesterId))
            .thenReturn(Optional.of(OrganizationMembership.create(organizationId, requesterId, role, NOW)));

        // Only administrators get as far as loading the organization
        if (role == OrganizationRole.ADMIN) {
            when(organizationRepository.findById(organizationId)).thenReturn(Optional.of(organization));
        }
    }
}
