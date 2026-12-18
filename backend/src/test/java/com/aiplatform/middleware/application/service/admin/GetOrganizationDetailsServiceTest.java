package com.aiplatform.middleware.application.service.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.admin.PlatformAccessDeniedException;
import com.aiplatform.middleware.application.port.in.admin.organization.OrganizationDetailView;
import com.aiplatform.middleware.application.port.in.admin.organization.get.GetOrganizationDetailsQuery;
import com.aiplatform.middleware.application.port.in.organization.OrganizationNotFoundException;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitation;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.organization.OrganizationId;
import com.aiplatform.middleware.domain.organization.OrganizationStatus;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.PlatformRole;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserStatus;

@ExtendWith(MockitoExtension.class)
class GetOrganizationDetailsServiceTest {

    private static final Instant NOW = Instant.parse("2026-03-10T10:00:00Z");

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrganizationMembershipRepository membershipRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrganizationInvitationRepository invitationRepository;

    private GetOrganizationDetailsService service;
    private User admin;
    private Organization organization;

    @BeforeEach
    void setUp() {
        service = new GetOrganizationDetailsService(
            organizationRepository, membershipRepository, userRepository, invitationRepository,
            new PlatformAccessPolicy(userRepository), Clock.fixed(NOW, ZoneOffset.UTC));
        admin = User.create(new Email("admin@platform.com"), "Ada", "Admin", NOW);
        organization = Organization.create("Acme", NOW);
    }

    @Test
    void shouldReturnOrganizationWithMembersAndPendingInvitations() {
        admin.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, NOW);
        User owner = User.create(new Email("owner@acme.com"), "Olga", "Owner", NOW);
        User suspended = User.create(new Email("bob@acme.com"), "Bob", "Member", NOW);
        suspended.suspend(NOW);
        OrganizationMembership ownerMembership = OrganizationMembership.create(
            organization.getId(), owner.getId(), OrganizationRole.ADMIN, NOW.minusSeconds(60));
        OrganizationMembership memberMembership = OrganizationMembership.create(
            organization.getId(), suspended.getId(), OrganizationRole.MEMBER, NOW);
        OrganizationInvitation expired = OrganizationInvitation.issue(
            organization.getId(), new Email("late@acme.com"), OrganizationRole.MEMBER, owner.getId(),
            "token-1", NOW.minus(Duration.ofDays(8)), Duration.ofDays(7));
        OrganizationInvitation pending = OrganizationInvitation.issue(
            organization.getId(), new Email("new@acme.com"), OrganizationRole.ADMIN, owner.getId(),
            "token-2", NOW, Duration.ofDays(7));

        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(organizationRepository.findById(organization.getId())).thenReturn(Optional.of(organization));
        when(membershipRepository.findByOrganizationId(organization.getId()))
            .thenReturn(List.of(ownerMembership, memberMembership));
        // Returned in a different order: the membership order must win
        when(userRepository.findAllByIds(List.of(owner.getId(), suspended.getId())))
            .thenReturn(List.of(suspended, owner));
        when(invitationRepository.findPendingByOrganizationId(organization.getId()))
            .thenReturn(List.of(pending, expired));

        OrganizationDetailView view = service.execute(query(organization.getId()));

        assertThat(view.organization().name()).isEqualTo("Acme");
        assertThat(view.organization().status()).isEqualTo(OrganizationStatus.INACTIVE);
        assertThat(view.members()).extracting(OrganizationDetailView.Member::email)
            .containsExactly("owner@acme.com", "bob@acme.com");
        OrganizationDetailView.Member bob = view.members().get(1);
        assertThat(bob.role()).isEqualTo(OrganizationRole.MEMBER);
        assertThat(bob.membershipStatus()).isEqualTo(MembershipStatus.ACTIVE);
        assertThat(bob.userStatus()).isEqualTo(UserStatus.SUSPENDED);
        assertThat(bob.platformAdmin()).isFalse();
        assertThat(bob.memberSince()).isEqualTo(NOW);
        assertThat(view.pendingInvitations())
            .extracting(invitation -> invitation.email() + ":" + invitation.expired())
            .containsExactly("new@acme.com:false", "late@acme.com:true");
    }

    @Test
    void shouldReturnEmptyListsForOrganizationWithoutMembers() {
        admin.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, NOW);
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(organizationRepository.findById(organization.getId())).thenReturn(Optional.of(organization));
        when(membershipRepository.findByOrganizationId(organization.getId())).thenReturn(List.of());
        when(invitationRepository.findPendingByOrganizationId(organization.getId())).thenReturn(List.of());

        OrganizationDetailView view = service.execute(query(organization.getId()));

        assertThat(view.members()).isEmpty();
        assertThat(view.pendingInvitations()).isEmpty();
        verify(userRepository, never()).findAllByIds(any());
    }

    @Test
    void shouldRejectRequesterWhoIsNotPlatformAdmin() {
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.execute(query(organization.getId())))
            .isInstanceOf(PlatformAccessDeniedException.class);
        verify(organizationRepository, never()).findById(any());
    }

    @Test
    void shouldFailForUnknownOrganization() {
        admin.grantPlatformRole(PlatformRole.PLATFORM_ADMIN, NOW);
        OrganizationId unknown = OrganizationId.generate();
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(organizationRepository.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(query(unknown)))
            .isInstanceOf(OrganizationNotFoundException.class);
    }

    private GetOrganizationDetailsQuery query(OrganizationId organizationId) {
        return new GetOrganizationDetailsQuery(organizationId, admin.getId());
    }
}
