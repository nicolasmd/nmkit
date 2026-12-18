package com.aiplatform.middleware.application.service.invitation;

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
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.aiplatform.middleware.application.port.in.organization.InvalidOrganizationInvitationException;
import com.aiplatform.middleware.application.port.in.organization.InvalidOrganizationInvitationException.Reason;
import com.aiplatform.middleware.application.port.in.organization.InvitationEmailMismatchException;
import com.aiplatform.middleware.application.port.in.organization.OrganizationSuspendedException;
import com.aiplatform.middleware.application.port.in.organization.invitation.accept.AcceptOrganizationInvitationCommand;
import com.aiplatform.middleware.application.port.in.organization.member.OrganizationMemberView;
import com.aiplatform.middleware.application.port.out.invitation.OrganizationInvitationRepository;
import com.aiplatform.middleware.application.port.out.membership.OrganizationMembershipRepository;
import com.aiplatform.middleware.application.port.out.organization.OrganizationRepository;
import com.aiplatform.middleware.application.port.out.user.EmailVerificationTokenRepository;
import com.aiplatform.middleware.application.port.out.user.UserRepository;
import com.aiplatform.middleware.domain.access.MembershipStatus;
import com.aiplatform.middleware.domain.access.OrganizationMembership;
import com.aiplatform.middleware.domain.access.OrganizationRole;
import com.aiplatform.middleware.domain.invitation.InvitationStatus;
import com.aiplatform.middleware.domain.invitation.OrganizationInvitation;
import com.aiplatform.middleware.domain.organization.Organization;
import com.aiplatform.middleware.domain.shared.SecretTokens;
import com.aiplatform.middleware.domain.user.Email;
import com.aiplatform.middleware.domain.user.User;
import com.aiplatform.middleware.domain.user.UserId;
import com.aiplatform.middleware.support.TestUsers;

@ExtendWith(MockitoExtension.class)
class AcceptOrganizationInvitationServiceTest {

    private static final Instant SENT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant NOW = SENT.plus(Duration.ofDays(1));
    private static final Duration VALIDITY = Duration.ofDays(7);
    private static final String TOKEN = "raw-token";

    @Mock private OrganizationInvitationRepository invitationRepository;
    @Mock private OrganizationRepository organizationRepository;
    @Mock private OrganizationMembershipRepository membershipRepository;
    @Mock private UserRepository userRepository;
    @Mock private EmailVerificationTokenRepository verificationTokenRepository;

    private AcceptOrganizationInvitationService service;
    private Organization organization;
    private User invitee;
    private OrganizationInvitation invitation;

    @BeforeEach
    void setUp() {
        organization = Organization.create("Acme", SENT);
        invitee = TestUsers.user("jane@acme.com");
        invitation = OrganizationInvitation.issue(
            organization.getId(), new Email("jane@acme.com"), OrganizationRole.ADMIN,
            UserId.generate(), TOKEN, SENT, VALIDITY);

        service = new AcceptOrganizationInvitationService(
            invitationRepository, organizationRepository, membershipRepository,
            userRepository, verificationTokenRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private AcceptOrganizationInvitationCommand command(User user) {
        return new AcceptOrganizationInvitationCommand(TOKEN, user.getId());
    }

    private void givenInvitation() {
        when(invitationRepository.findByTokenHashForUpdate(SecretTokens.hashOf(TOKEN))).thenReturn(Optional.of(invitation));
    }

    private void givenUser(User user) {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
    }

    private void givenOrganization() {
        when(organizationRepository.findById(organization.getId())).thenReturn(Optional.of(organization));
    }

    @Test
    void shouldCreateMembershipWithInvitedRoleAndVerifyEmail() {
        givenInvitation();
        givenUser(invitee);
        givenOrganization();
        when(membershipRepository.findByOrganizationIdAndUserId(organization.getId(), invitee.getId()))
            .thenReturn(Optional.empty());

        OrganizationMemberView result = service.execute(command(invitee));

        ArgumentCaptor<OrganizationMembership> membership = ArgumentCaptor.forClass(OrganizationMembership.class);
        verify(membershipRepository).save(membership.capture());
        assertThat(membership.getValue().getRole()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(membership.getValue().getCreatedAt()).isEqualTo(NOW);

        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
        assertThat(invitation.getAcceptedBy()).contains(invitee.getId());
        verify(invitationRepository).save(invitation);

        assertThat(invitee.isEmailVerified()).isTrue();
        verify(userRepository).save(invitee);
        verify(verificationTokenRepository).deleteUnusedByUserId(invitee.getId());

        assertThat(result.role()).isEqualTo(OrganizationRole.ADMIN);
        assertThat(result.email()).isEqualTo("jane@acme.com");
    }

    @Test
    void shouldNotTouchUserWhoseEmailIsAlreadyVerified() {
        invitee.verifyEmail(SENT);
        givenInvitation();
        givenUser(invitee);
        givenOrganization();
        when(membershipRepository.findByOrganizationIdAndUserId(organization.getId(), invitee.getId()))
            .thenReturn(Optional.empty());

        service.execute(command(invitee));

        verify(userRepository, never()).save(any());
        verify(verificationTokenRepository, never()).deleteUnusedByUserId(any());
    }

    @Test
    void shouldKeepExistingMembershipAsItIs() {
        OrganizationMembership suspended = OrganizationMembership.create(
            organization.getId(), invitee.getId(), OrganizationRole.MEMBER, SENT);
        suspended.suspend(SENT);
        givenInvitation();
        givenUser(invitee);
        givenOrganization();
        when(membershipRepository.findByOrganizationIdAndUserId(organization.getId(), invitee.getId()))
            .thenReturn(Optional.of(suspended));

        OrganizationMemberView result = service.execute(command(invitee));

        // An invitation never reactivates a suspended member nor changes their role
        verify(membershipRepository, never()).save(any());
        assertThat(result.status()).isEqualTo(MembershipStatus.SUSPENDED);
        assertThat(result.role()).isEqualTo(OrganizationRole.MEMBER);
        assertThat(invitation.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
    }

    @Test
    void shouldBeIdempotentForTheUserWhoAccepted() {
        invitation.accept(invitee.getId(), SENT);
        OrganizationMembership membership = OrganizationMembership.create(
            organization.getId(), invitee.getId(), OrganizationRole.ADMIN, SENT);
        givenInvitation();
        givenUser(invitee);
        when(membershipRepository.findByOrganizationIdAndUserId(organization.getId(), invitee.getId()))
            .thenReturn(Optional.of(membership));

        OrganizationMemberView result = service.execute(command(invitee));

        assertThat(result.userId()).isEqualTo(invitee.getId().value());
        verify(membershipRepository, never()).save(any());
        verify(invitationRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvitationAcceptedByAnotherUser() {
        invitation.accept(UserId.generate(), SENT);
        givenInvitation();
        givenUser(invitee);

        assertThatThrownBy(() -> service.execute(command(invitee)))
            .isInstanceOfSatisfying(InvalidOrganizationInvitationException.class,
                e -> assertThat(e.getReason()).isEqualTo(Reason.INVALID));
    }

    @Test
    void shouldRejectRevokedInvitation() {
        invitation.revoke(SENT);
        givenInvitation();
        givenUser(invitee);

        assertThatThrownBy(() -> service.execute(command(invitee)))
            .isInstanceOfSatisfying(InvalidOrganizationInvitationException.class,
                e -> assertThat(e.getReason()).isEqualTo(Reason.INVALID));
    }

    @Test
    void shouldRejectUnknownToken() {
        when(invitationRepository.findByTokenHashForUpdate(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(command(invitee)))
            .isInstanceOfSatisfying(InvalidOrganizationInvitationException.class,
                e -> assertThat(e.getReason()).isEqualTo(Reason.INVALID));
    }

    @Test
    void shouldRejectExpiredInvitation() {
        OrganizationInvitation old = OrganizationInvitation.issue(
            organization.getId(), new Email("jane@acme.com"), OrganizationRole.MEMBER,
            UserId.generate(), TOKEN, NOW.minus(VALIDITY), VALIDITY);
        when(invitationRepository.findByTokenHashForUpdate(SecretTokens.hashOf(TOKEN))).thenReturn(Optional.of(old));
        givenUser(invitee);

        assertThatThrownBy(() -> service.execute(command(invitee)))
            .isInstanceOfSatisfying(InvalidOrganizationInvitationException.class,
                e -> assertThat(e.getReason()).isEqualTo(Reason.EXPIRED));
    }

    @Test
    void shouldRejectAccountWithAnotherEmail() {
        User someoneElse = TestUsers.user("john@acme.com");
        givenInvitation();
        givenUser(someoneElse);

        assertThatThrownBy(() -> service.execute(command(someoneElse)))
            .isInstanceOf(InvitationEmailMismatchException.class);

        verify(membershipRepository, never()).save(any());
        assertThat(invitation.isPending()).isTrue();
    }

    @Test
    void shouldRejectSuspendedOrganization() {
        organization.suspend(SENT);
        givenInvitation();
        givenUser(invitee);
        givenOrganization();

        assertThatThrownBy(() -> service.execute(command(invitee)))
            .isInstanceOf(OrganizationSuspendedException.class);

        verify(membershipRepository, never()).save(any());
    }
}
